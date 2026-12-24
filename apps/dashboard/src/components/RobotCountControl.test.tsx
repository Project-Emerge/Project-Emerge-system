import { act, cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, it, vi } from "vitest";
import { RobotCountControl } from "./RobotCountControl";
import { useDashboardStore } from "../store/dashboard-store";
import { ROSTER_SETTLE_MS } from "../services/use-robot-roster";

const gateway = vi.hoisted(() => ({ publish: vi.fn().mockResolvedValue(undefined) }));

vi.mock("../services/gateway-context", () => ({
  useGatewayClient: () => gateway,
}));

// Robot ids as the simulator names them: 000000, 000001, ...
function robotIds(howMany: number): string[] {
  return Array.from({ length: howMany }, (_, index) => index.toString(16).toUpperCase().padStart(6, "0"));
}

afterEach(() => {
  cleanup();
  gateway.publish.mockClear();
  useDashboardStore.getState().resetForTests();
});

describe("robot count control", () => {
  it("starts from the robots the dashboard sees when no roster was published", () => {
    useDashboardStore.setState({ posedRobotIds: robotIds(12) });
    render(<RobotCountControl />);
    expect(screen.getByText("12 robot")).toBeInTheDocument();
  });

  it("clicking + asks the simulator for the same robots plus a new one", () => {
    useDashboardStore.setState({ posedRobotIds: robotIds(12), rosterSettled: true });
    render(<RobotCountControl />);

    fireEvent.click(screen.getByRole("button", { name: "Aggiungi un robot" }));

    expect(gateway.publish).toHaveBeenCalledWith("/config/robots", { ids: robotIds(13) });
    expect(screen.getByText("13 robot")).toBeInTheDocument();
  });

  it("two quick clicks add two different robots, even before they appear", () => {
    useDashboardStore.setState({ posedRobotIds: robotIds(12), rosterSettled: true });
    render(<RobotCountControl />);
    const add = screen.getByRole("button", { name: "Aggiungi un robot" });

    fireEvent.click(add);
    fireEvent.click(add);

    expect(gateway.publish).toHaveBeenNthCalledWith(1, "/config/robots", { ids: robotIds(13) });
    expect(gateway.publish).toHaveBeenNthCalledWith(2, "/config/robots", { ids: robotIds(14) });
  });

  it("after a robot was removed, the new one reuses its id", () => {
    useDashboardStore.setState({ roster: ["000000", "000002"], posedRobotIds: ["000000", "000002"] });
    render(<RobotCountControl />);

    fireEvent.click(screen.getByRole("button", { name: "Aggiungi un robot" }));

    expect(gateway.publish).toHaveBeenCalledWith("/config/robots", { ids: ["000000", "000002", "000001"] });
  });

  it("cannot go above 20 robots", () => {
    useDashboardStore.setState({ posedRobotIds: robotIds(20) });
    render(<RobotCountControl />);
    expect(screen.getByRole("button", { name: "Aggiungi un robot" })).toBeDisabled();
  });

  it("says when the command could not be sent", async () => {
    gateway.publish.mockRejectedValueOnce(new Error("Gateway unavailable"));
    useDashboardStore.setState({ posedRobotIds: robotIds(12), rosterSettled: true });
    render(<RobotCountControl />);

    fireEvent.click(screen.getByRole("button", { name: "Aggiungi un robot" }));

    expect(await screen.findByText("Comando non inviato al simulatore")).toBeInTheDocument();
  });

  it("puts the old roster back if the command could not be sent", async () => {
    gateway.publish.mockRejectedValueOnce(new Error("Gateway unavailable"));
    useDashboardStore.setState({ roster: ["000000", "000001"], posedRobotIds: ["000000", "000001"] });
    render(<RobotCountControl />);

    fireEvent.click(screen.getByRole("button", { name: "Aggiungi un robot" }));

    await screen.findByText("Comando non inviato al simulatore");
    expect(useDashboardStore.getState().roster).toEqual(["000000", "000001"]);
  });

  it("with no roster published, a command that could not be sent hides nobody", async () => {
    gateway.publish.mockRejectedValueOnce(new Error("Gateway unavailable"));
    useDashboardStore.setState({ posedRobotIds: robotIds(3), rosterSettled: true });
    render(<RobotCountControl />);

    fireEvent.click(screen.getByRole("button", { name: "Aggiungi un robot" }));

    await screen.findByText("Comando non inviato al simulatore");
    expect(useDashboardStore.getState().roster).toBeNull();
  });

  it("with no roster published, + waits until the poses of every robot had time to arrive", () => {
    vi.useFakeTimers();
    try {
      useDashboardStore.setState({ posedRobotIds: robotIds(7) });
      render(<RobotCountControl />);
      const add = screen.getByRole("button", { name: "Aggiungi un robot" });
      expect(add).toBeDisabled();

      act(() => {
        vi.advanceTimersByTime(ROSTER_SETTLE_MS);
      });

      expect(add).toBeEnabled();
    } finally {
      vi.useRealTimers();
    }
  });
});
