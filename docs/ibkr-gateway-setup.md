# IBKR Gateway Setup

Minimum viable setup for running ThetaGang against an IBKR account through the
IBC-managed IB Gateway. This uses the bundled Docker image, which starts IB
Gateway via [IBC](https://github.com/IbcAlpha/IBC) for you — you do not need to
install or launch the gateway yourself.

> **Live trading places real orders with real money.** Start in paper mode,
> verify a clean dry run, and only switch to `--live` once you trust the config.

## Prerequisites

- Docker installed and running.
- An IBKR account (paper to start; live when ready) with API access enabled.
- Your IBKR username, password, and account number.

## Quick start

Credentials are read from the environment and rendered only into the untracked
`run/` directory — they are never written into the repository.

Paper trading (safe default):

```console
IB_USERID=your_user \
IB_PASSWORD=your_pass \
IB_ACCOUNT=DU1234567 \
  scripts/setup-gateway.sh
```

Live trading (requires typing `LIVE` to confirm):

```console
IB_USERID=your_user \
IB_PASSWORD=your_pass \
IB_ACCOUNT=U1234567 \
IB_SECOND_FACTOR_DEVICE="IB Key" \
  scripts/setup-gateway.sh --live
```

The script:

1. Renders `run/config.ini` (IBC) and `run/thetagang.toml` from the repo
   samples, substituting your credentials, account, and trading mode.
2. Pulls the `brndnmtthws/thetagang:main` image (pass `--build` to build
   locally instead).
3. Runs a **dry run** first — this connects to the gateway and prints the
   proposed orders without submitting anything.

After the dry run looks right, launch a real run:

```console
docker run --rm -i --net host \
    -v "$(pwd)/run:/etc/thetagang" \
    brndnmtthws/thetagang:main \
    --config /etc/thetagang/thetagang.toml
```

## What gets configured

| Setting | File | Value |
| --- | --- | --- |
| IBKR login | `config.ini` | `IbLoginId`, `IbPassword` |
| Trading mode | `config.ini` + `thetagang.toml` | `paper` or `live` |
| 2FA device | `config.ini` | `SecondFactorDevice` (optional) |
| Account number | `thetagang.toml` | `[runtime.account] number` |
| API port | `config.ini` (`OverrideTwsApiPort=7497`) | matches `[runtime.watchdog] port` |

Everything else keeps the repo defaults: incoming API connections are accepted,
`ReadOnlyApi=no` (orders allowed), and `AllowBlindTrading=no`.

## Options

| Flag | Effect |
| --- | --- |
| `--live` | Target live trading (interactive confirmation required). |
| `--run-dir <path>` | Where to render config (default `./run`). |
| `--image <ref>` | Docker image to use. |
| `--build` | Build the image locally instead of pulling. |
| `--no-dry-run` | Skip the mandatory dry run (not recommended). |
| `--yes` | Skip the live confirmation prompt (for CI/automation). |

## Platform notes

- **Linux:** `--net host` lets the container reach the gateway on `127.0.0.1`
  (the script's default).
- **macOS/Windows:** `--net host` is unsupported. Use `-p 7497:7497` and set
  `[runtime.watchdog] host = "host.docker.internal"` in `run/thetagang.toml`.

## Already run your own gateway?

If you start IB Gateway/TWS yourself, skip IBC entirely and point ThetaGang at
it with `--without-ibc`, ensuring `[runtime.watchdog] host`/`port` and
`clientId` match your gateway's API settings. See the README's
"Running without IBC" section.
