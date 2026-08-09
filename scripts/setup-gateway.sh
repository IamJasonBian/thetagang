#!/usr/bin/env bash
#
# setup-gateway.sh — minimum viable IBKR gateway setup for ThetaGang.
#
# Scaffolds a run directory containing the IBC `config.ini` and a
# `thetagang.toml` wired for the IBC-managed IB Gateway, then launches the
# bundled Docker image (which runs IB Gateway via IBC for you). This follows
# the recommended "Up and running with Docker" path from the README.
#
# Credentials are NEVER written into the repository. They are read from the
# environment (or an untracked env file) and rendered only into the run
# directory, which is gitignored.
#
# Live trading is gated: the script runs in `paper` mode unless you pass
# `--live` AND type the confirmation prompt. A dry run is always executed
# first so you can verify connectivity before any real orders are possible.
#
# Usage:
#   IB_USERID=... IB_PASSWORD=... IB_ACCOUNT=U1234567 \
#     scripts/setup-gateway.sh [options]
#
# Options:
#   --live                 Target live trading (requires interactive confirm).
#   --run-dir <path>       Run directory to render config into (default ./run).
#   --image <ref>          Docker image to use (default brndnmtthws/thetagang:main).
#   --build                Build the image locally instead of pulling.
#   --no-dry-run           Skip the mandatory dry run (not recommended).
#   --yes                  Skip the interactive live confirmation (for CI/automation).
#   -h, --help             Show this help.
#
# Environment:
#   IB_USERID              IBKR username (required).
#   IB_PASSWORD            IBKR password (required).
#   IB_ACCOUNT             IBKR account number (required, e.g. U1234567 for live).
#   IB_SECOND_FACTOR_DEVICE  Optional IBKR 2FA device name (e.g. "IB Key").

set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

# --- defaults -----------------------------------------------------------------
TRADING_MODE="paper"
RUN_DIR="${REPO_ROOT}/run"
IMAGE="brndnmtthws/thetagang:main"
BUILD_IMAGE="no"
DRY_RUN="yes"
ASSUME_YES="no"

# --- arg parsing --------------------------------------------------------------
while [[ $# -gt 0 ]]; do
  case "$1" in
    --live) TRADING_MODE="live"; shift ;;
    --run-dir) RUN_DIR="$2"; shift 2 ;;
    --image) IMAGE="$2"; shift 2 ;;
    --build) BUILD_IMAGE="yes"; shift ;;
    --no-dry-run) DRY_RUN="no"; shift ;;
    --yes) ASSUME_YES="yes"; shift ;;
    -h|--help)
      sed -n '2,40p' "${BASH_SOURCE[0]}" | sed 's/^# \{0,1\}//'
      exit 0 ;;
    *) echo "error: unknown option: $1" >&2; exit 2 ;;
  esac
done

die() { echo "error: $*" >&2; exit 1; }

# --- prerequisites ------------------------------------------------------------
command -v docker >/dev/null 2>&1 || die "docker is not installed or not on PATH"

: "${IB_USERID:?set IB_USERID to your IBKR username}"
: "${IB_PASSWORD:?set IB_PASSWORD to your IBKR password}"
: "${IB_ACCOUNT:?set IB_ACCOUNT to your IBKR account number (e.g. U1234567)}"
IB_SECOND_FACTOR_DEVICE="${IB_SECOND_FACTOR_DEVICE:-}"

# --- live-trading safety gate -------------------------------------------------
if [[ "${TRADING_MODE}" == "live" ]]; then
  if [[ "${IB_ACCOUNT}" == D* ]]; then
    die "IB_ACCOUNT '${IB_ACCOUNT}' looks like a paper account (D-prefixed) but --live was requested"
  fi
  if [[ "${ASSUME_YES}" != "yes" ]]; then
    echo "############################################################"
    echo "# LIVE TRADING will place REAL orders on account ${IB_ACCOUNT}."
    echo "# You are responsible for all trades placed by this bot."
    echo "############################################################"
    read -r -p 'Type LIVE to continue, anything else to abort: ' confirm
    [[ "${confirm}" == "LIVE" ]] || die "aborted (live not confirmed)"
  fi
fi

echo "==> Trading mode: ${TRADING_MODE}"
echo "==> Run directory: ${RUN_DIR}"

# --- render run directory -----------------------------------------------------
mkdir -p "${RUN_DIR}/data"

# IBC config.ini: substitute credentials, trading mode, and 2FA device.
# Everything else keeps the repo defaults (API port 7497, accept incoming
# connections, ReadOnlyApi=no) which the bundled thetagang.toml is wired for.
sed \
  -e "s/^IbLoginId=.*/IbLoginId=${IB_USERID}/" \
  -e "s/^IbPassword=.*/IbPassword=${IB_PASSWORD}/" \
  -e "s/^TradingMode=.*/TradingMode=${TRADING_MODE}/" \
  -e "s/^SecondFactorDevice=.*/SecondFactorDevice=${IB_SECOND_FACTOR_DEVICE}/" \
  "${REPO_ROOT}/ibc-config.ini" > "${RUN_DIR}/config.ini"

# thetagang.toml: substitute account number, IBC credentials, and trading mode.
# The [runtime.ibc] userid/password mirror the IBC login so ib_async can drive
# the gateway; ibcIni already points at /etc/thetagang/config.ini in-container.
sed \
  -e "s/^number = \".*\"/number = \"${IB_ACCOUNT}\"/" \
  -e "s/^userid *=.*/userid      = '${IB_USERID}'/" \
  -e "s/^password *=.*/password    = '${IB_PASSWORD}'/" \
  -e "s/^tradingMode = '.*'/tradingMode = '${TRADING_MODE}'/" \
  "${REPO_ROOT}/thetagang.toml" > "${RUN_DIR}/thetagang.toml"

# Lock down the rendered secrets.
chmod 600 "${RUN_DIR}/config.ini" "${RUN_DIR}/thetagang.toml"

echo "==> Rendered ${RUN_DIR}/config.ini and ${RUN_DIR}/thetagang.toml"

# --- image --------------------------------------------------------------------
if [[ "${BUILD_IMAGE}" == "yes" ]]; then
  echo "==> Building image locally: ${IMAGE}"
  echo "    (requires ./tws/Jts from extract-installer.sh and a built wheel in ./dist)"
  docker build -t "${IMAGE}" "${REPO_ROOT}"
else
  echo "==> Pulling image: ${IMAGE}"
  docker pull "${IMAGE}"
fi

# --- run helpers --------------------------------------------------------------
# On Linux, --net host lets the container reach the gateway on 127.0.0.1.
# On macOS/Windows, swap to `-p 7497:7497` and set watchdog.host to
# host.docker.internal in the rendered thetagang.toml.
run_container() {
  docker run --rm -i --net host \
    -v "${RUN_DIR}:/etc/thetagang" \
    "${IMAGE}" \
    --config /etc/thetagang/thetagang.toml "$@"
}

# --- dry run ------------------------------------------------------------------
if [[ "${DRY_RUN}" == "yes" ]]; then
  echo "==> Dry run (verifies connectivity and config; submits NO orders)"
  run_container --dry-run
  echo
  echo "Dry run complete. To trade for real, run:"
  echo "  docker run --rm -i --net host -v ${RUN_DIR}:/etc/thetagang ${IMAGE} --config /etc/thetagang/thetagang.toml"
else
  echo "==> Skipping dry run; launching ThetaGang (${TRADING_MODE})"
  run_container
fi
