var prepareCmd = `
npm version \${nextRelease.version} --no-git-tag-version --allow-same-version --workspaces --include-workspace-root --no-workspaces-update || exit 1
sed -i '/^version = /s/".*"/"\${nextRelease.version}"/' apps/vision/pyproject.toml apps/robot-emulator/pyproject.toml || exit 1
sed -i '/^name = "vision-system"/{n;s/".*"/"\${nextRelease.version}"/}' apps/vision/uv.lock || exit 1
sed -i '/version := /s/".*"/"\${nextRelease.version}"/' apps/aggregate-runtime/build.sbt || exit 1
sed -i '/"name": "@project-emerge/{n;s/: ".*"/: "\${nextRelease.version}"/}' package-lock.json || exit 1
sed -i '/^ *version = /s/".*"/"\${nextRelease.version}"/' apps/vision/flake.nix || exit 1
sed -i '/^__version__ = /s/".*"/"\${nextRelease.version}"/' apps/vision/src/vision_system/__init__.py || exit 1
`
var config = require('semantic-release-preconfigured-conventional-commits');
config.plugins.push(
    ["@semantic-release/exec", {
        "prepareCmd": prepareCmd,
    }],
    "@semantic-release/github",
    ["@semantic-release/git", {
        "assets": [
            "CHANGELOG.md",
            "package.json",
            "package-lock.json",
            "apps/dashboard/package.json",
            "apps/vision/pyproject.toml",
            "apps/vision/uv.lock",
            "apps/robot-emulator/pyproject.toml",
            "apps/aggregate-runtime/build.sbt",
            "apps/vision/flake.nix",
            "apps/vision/src/vision_system/__init__.py",
        ],
    }],
)
module.exports = config