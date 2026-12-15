import { beforeEach, describe, expect, it } from "vitest";
import { useDashboardStore } from "./dashboard-store";

function ingest(topic: string, payload: unknown): void {
  useDashboardStore.getState().ingestMqttMessage({ topic, payload, receivedAt: Date.now() });
}

describe("stato del vicinato nello store", () => {
  beforeEach(() => useDashboardStore.getState().resetForTests());

  it("memorizza i vicini per robot", () => {
    ingest("/neighbors/A1B2C3", ["D4E5F6"]);
    expect(useDashboardStore.getState().neighbors).toEqual({ A1B2C3: ["D4E5F6"] });
  });

  it("non ricrea la mappa quando il vicinato viene ripubblicato invariato", () => {
    ingest("/neighbors/A1B2C3", ["D4E5F6"]);
    const first = useDashboardStore.getState().neighbors;
    ingest("/neighbors/A1B2C3", ["D4E5F6"]);
    expect(useDashboardStore.getState().neighbors).toBe(first);
  });

  it("aggiorna la mappa quando il vicinato cambia", () => {
    ingest("/neighbors/A1B2C3", ["D4E5F6"]);
    const first = useDashboardStore.getState().neighbors;
    ingest("/neighbors/A1B2C3", ["D4E5F6", "AABBCC"]);
    expect(useDashboardStore.getState().neighbors).not.toBe(first);
    expect(useDashboardStore.getState().neighbors.A1B2C3).toEqual(["D4E5F6", "AABBCC"]);
  });

  it("non crea robot nella barra laterale a partire dal solo vicinato", () => {
    ingest("/neighbors/A1B2C3", ["D4E5F6"]);
    expect(useDashboardStore.getState().robotIds).toEqual([]);
  });
});

describe("robot tolti dal simulatore (/config/robots)", () => {
  beforeEach(() => useDashboardStore.getState().resetForTests());

  const pose = { x_m: 1, y_m: 2, heading_rad: 0, speed_m_s: 0, position_variance_m2: 0.01, timestamp_us: 1 };

  it("dimentica i robot che non sono più nella lista", () => {
    ingest("/pose/000000", pose);
    ingest("/pose/000001", pose);
    ingest("/neighbors/000000", ["000001"]);
    ingest("/config/robots", { ids: ["000000"] });

    const state = useDashboardStore.getState();
    expect(state.robotIds).toEqual(["000000"]);
    expect(state.posedRobotIds).toEqual(["000000"]);
    expect(state.robots["000001"]).toBeUndefined();
    expect(state.neighbors["000000"]).toEqual([]);
  });

  it("una posa in ritardo o un /aggregate retained non riportano indietro il fantasma", () => {
    ingest("/config/robots", { ids: ["000000"] });
    ingest("/pose/000001", pose);
    ingest("/aggregate/000001", { program: "counter", value: 12 });
    ingest("/neighbors/000001", ["000000"]);

    const state = useDashboardStore.getState();
    expect(state.robotIds).toEqual([]);
    expect(state.neighbors).toEqual({});
  });

  it("accetta i robot nuovi appena entrano nella lista", () => {
    ingest("/config/robots", { ids: ["000000"] });
    ingest("/config/robots", { ids: ["000000", "000001"] });
    ingest("/pose/000001", pose);
    expect(useDashboardStore.getState().robotIds).toEqual(["000001"]);
  });

  it("senza lista pubblicata si comporta come prima", () => {
    ingest("/pose/A1B2C3", pose);
    expect(useDashboardStore.getState().robotIds).toEqual(["A1B2C3"]);
  });

  it("mostra un robot vero anche se non è nella lista", () => {
    ingest("/config/robots", { ids: ["000000"] });
    ingest("/pose/A1B2C3", pose);
    expect(useDashboardStore.getState().robotIds).toContain("A1B2C3");
  });
});
