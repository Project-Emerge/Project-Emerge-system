import { describe, expect, it } from "vitest";
import { withNewRobot, withoutRobot } from "./robot-roster";

describe("robot roster", () => {
  it("adds the next id, in hexadecimal", () => {
    expect(withNewRobot(["000000", "000001", "000002","000003","000004","000005","000006","000007","000008", "000009", "00000A", "00000B"])).toEqual(["000000", "000001", "000002","000003","000004","000005","000006","000007","000008", "000009", "00000A", "00000B", "00000C"]);
  });

  it("reuses the id of a removed robot", () => {
    expect(withNewRobot(["000000", "000002"])).toEqual(["000000", "000002", "000001"]);
  });

  it("starts from 000000 when there is no robot", () => {
    expect(withNewRobot([])).toEqual(["000000"]);
  });

  it("does not go past 20 robots", () => {
    const full = Array.from({ length: 20 }, (_, index) => index.toString(16).toUpperCase().padStart(6, "0"));
    expect(withNewRobot(full)).toEqual(full);
  });

  it("removes exactly the chosen robot", () => {
    expect(withoutRobot(["000000", "000003", "000004"], "000003")).toEqual(["000000", "000004"]);
  });

  it("never removes the last robot", () => {
    expect(withoutRobot(["000000"], "000000")).toEqual(["000000"]);
  });

  it("leaves the roster alone for an unknown robot", () => {
    expect(withoutRobot(["000000", "000001"], "00000F")).toEqual(["000000", "000001"]);
  });
});
