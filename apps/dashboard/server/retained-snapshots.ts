import type { GatewayMqttMessage } from "../shared/protocol.js";

/**
 * Remembers the last message of each topic, for the pages that connect later. An empty payload is
 * how a retained topic gets cleared on the broker (e.g. the simulator clears the topics of a
 * removed robot): the topic is forgotten, so a page opened later does not get the old value back.
 */
export function rememberMessage(snapshots: Map<string, GatewayMqttMessage>, message: GatewayMqttMessage): void {
  if (message.payload === "") {
    snapshots.delete(message.topic);
  } else {
    snapshots.set(message.topic, message);
  }
}
