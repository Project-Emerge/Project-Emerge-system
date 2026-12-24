import { useState } from "react";
import { MAX_SIMULATED_ROBOTS } from "../../shared/protocol";
import { withNewRobot } from "../domain/robot-roster";
import { useLocale } from "../services/locale-context";
import { useRobotRoster } from "../services/use-robot-roster";

/**
 * Shows how many simulated robots are running and adds one more.
 * Removing a robot happens on its card in the sidebar, where the user picks which one.
 */
export function RobotCountControl(): React.JSX.Element {
  const { t } = useLocale();
  const { current, ready, publishRoster } = useRobotRoster();
  const [failed, setFailed] = useState(false);

  function addRobot(): void {
    publishRoster(withNewRobot(current))
      .then(() => setFailed(false))
      .catch(() => setFailed(true));
  }

  return (
    <div className="neighborhood-control" role="group" aria-label={t.robotCount.ariaLabel}>
      <button
        type="button"
        className="secondary-button"
        aria-label={t.robotCount.add}
        disabled={!ready || current.length >= MAX_SIMULATED_ROBOTS}
        onClick={addRobot}
      >
        +
      </button>
      <span aria-live="polite">{t.robotCount.count(current.length)}</span>
      {failed && <span className="neighborhood-error">{t.robotCount.failed}</span>}
    </div>
  );
}
