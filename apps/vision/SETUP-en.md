# Vision system setup

## 0. Before you start

Connect all the cameras to the PC that acts as the server. You can use from 1 to 4 cameras, but more than one is better: more cameras give a better perception of the space and make the arena bigger. Plug them into the rear USB ports of the PC (the ones on the motherboard).

A camera can be used by only one program at a time. If the project is already running, the `vision` Docker container keeps the cameras for itself: stop it first, from the root of the repository:

```bash
docker compose stop vision
```

## 1. Assign the cameras

Select the video sources:

```bash
uv run vision-select-cameras \
  --base config.example.json \
  --output config.local.json \
  --force
```

The window shows one frame for each camera found. The label at the top of each frame shows its video source (`source N`); once assigned, it also shows the camera name (`source N -> cam_0`). The line at the top of the window lists all the assignments.

Click a camera frame, then press a number key to assign it. Names start from 0: key `1` = `cam_0`, key `2` = `cam_1`, and so on. Press `ENTER` to save (`U` unassigns the selected frame, `C` clears all, `R` scans the cameras again, `ESC` cancels).
If a camera does not show up, another program is probably using it (see section 0): stop it and press `R`.

## 2. Create the arena

Place 4 markers on the floor at the corners of a square, all with the arrow pointing the same way. The ID and the arrow are written on the back of each marker: check them before you lay the marker face up.

In `config.local.json`, write the IDs of these 4 reference markers in `"reference_ids": []`.

If `reference-markers.json` and the stitching files already exist, delete them first, then run:

```bash
uv run vision-reference-stitch \
  --config config.local.json \
  --camera all \
  --marker-size-m 0.07 \
  --output reference-markers.json \
  --force
```

Stitching is automatic: if the tags in the picture are not correct, run it again.
Then click the 4 markers (origin, +X, +X+Y, +Y) and press `ENTER`. The terminal asks for the distances between the markers: measure them from the centre of one tag to the centre of the next, in metres.

## 3. Calibrate the cameras

To put all the cameras on the same axes, run the extrinsic calibration: it finds the position of each camera relative to the arena.

```bash
uv run vision-calibrate --config config.local.json extrinsics --camera all --allow-low-quality
```

With `--allow-low-quality` the calibration is saved even when its quality is low: run it again until the result on screen is green. Then press `ENTER`.

## 4. Check that it works

```bash
uv run vision-localizer --config config.local.json --no-mqtt --debug
```

If nothing is detected, the auto markers are probably disabled. In `config.local.json`:

```json
"auto_mobile_markers": {
  "default_size_m": 0.07,
  "enabled": true,
  "ignored_ids": []
}
```

**Put the robots in the arena**

If everything is green, put the robots in the arena, each one with its marker on top.

## 5. Start the system

From the root of the repository, start the project with Docker.

**One PC with all the cameras** (the setup above):

```bash
make up
```

This starts everything: broker, dashboard, aggregate runtime, neighborhood system and `vision`, which reads all the cameras of this PC.

**Cameras on more than one PC**: follow the "Nodo centrale" and "Nodo remoto" sections of `SETUP.md`, then start the rest with `make up-core` (not `make up`, or every position is published twice).

Then open the dashboard at `http://localhost:8787`:

1. **Settings → Marker mapping**: tell which marker is on which robot.
2. **Formation & parameters**: choose a formation and a leader, then apply. This moves the real robots.

To stop everything: `make down`.
