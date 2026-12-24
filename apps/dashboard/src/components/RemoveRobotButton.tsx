import { useState } from "react";
import { withoutRobot } from "../domain/robot-roster";
import { useLocale } from "../services/locale-context";
import { useRobotRoster } from "../services/use-robot-roster";

/** Removes this simulated robot from the world; the last one cannot be removed. */
export function RemoveRobotButton({ robotId }: { robotId: string }): React.JSX.Element {
  const { t } = useLocale();
  const { current, ready, publishRoster } = useRobotRoster();
  const [failed, setFailed] = useState(false);

  function removeRobot(): void {
    publishRoster(withoutRobot(current, robotId)).catch(() => setFailed(true));
  }

  return (
    <div className="remove-robot">
      <button
        type="button"
        className="drive-stop"
        disabled={!ready || current.length <= 1}
        onClick={removeRobot}
      >
        {t.robotCount.removeThis(robotId)}
      </button>
      {failed && <span className="neighborhood-error">{t.robotCount.failed}</span>}
    </div>
  );
}
