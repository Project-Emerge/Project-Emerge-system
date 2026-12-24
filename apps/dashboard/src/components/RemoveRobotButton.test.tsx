import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { RemoveRobotButton } from "./RemoveRobotButton";
import { useDashboardStore } from "../store/dashboard-store";

const gateway = vi.hoisted(() => ({ publish: vi.fn().mockResolvedValue(undefined) }));

vi.mock("../services/gateway-context", () => ({
  useGatewayClient: () => gateway,
}));

afterEach(() => {
  cleanup();
  gateway.publish.mockClear();
  useDashboardStore.getState().resetForTests();
});

describe("remove robot button", () => {
  it("asks the simulator for every robot but the chosen one", () => {
    useDashboardStore.setState({ posedRobotIds: ["000000", "000001", "000002", "000003"], rosterSettled: true });
    render(<RemoveRobotButton robotId="000001" />);

    fireEvent.click(screen.getByRole("button", { name: "Togli il robot 000001" }));

    expect(gateway.publish).toHaveBeenCalledWith("/config/robots", { ids: ["000000", "000002", "000003"] });
  });

  it("forgets the robot at once, without waiting for the simulator", () => {
    useDashboardStore.setState({
      robotIds: ["000000", "000001"],
      posedRobotIds: ["000000", "000001"],
      selectedRobotId: "000001",
      rosterSettled: true,
    });
    render(<RemoveRobotButton robotId="000001" />);

    fireEvent.click(screen.getByRole("button", { name: "Togli il robot 000001" }));

    const state = useDashboardStore.getState();
    expect(state.robotIds).toEqual(["000000"]);
    expect(state.posedRobotIds).toEqual(["000000"]);
    expect(state.selectedRobotId).toBeNull();
  });

  it("cannot remove the last robot", () => {
    useDashboardStore.setState({ posedRobotIds: ["000000"] });
    render(<RemoveRobotButton robotId="000000" />);
    expect(screen.getByRole("button", { name: "Togli il robot 000000" })).toBeDisabled();
  });

  it("is usable at once when a roster was published", () => {
    useDashboardStore.setState({ roster: ["000000", "000001"], posedRobotIds: ["000000", "000001"] });
    render(<RemoveRobotButton robotId="000001" />);
    expect(screen.getByRole("button", { name: "Togli il robot 000001" })).toBeEnabled();
  });
});
