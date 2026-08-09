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

## Networking

The key thing to understand: **everything runs inside one container, and the
bot talks to the gateway over loopback.** No ports need to be published for the
bot to trade.

```
                       Docker container
  ┌───────────────────────────────────────────────────────────┐
  │                                                             │
  │   thetagang (Python / ib_async)                            │
  │        │                                                    │
  │        │ 1. IBC(1045, ...) launches the gateway            │
  │        ▼                                                    │
  │   IBC ──► IB Gateway (Java/Swing GUI) ──► Xvfb :1          │
  │            │      (headless virtual display; IBC clicks     │
  │            │       the login/config dialogs for you)        │
  │            │                                                 │
  │            │ 2. gateway listens on the API socket           │
  │            ▼                                                 │
  │        127.0.0.1:7497  ◄── 3. Watchdog connects ib_async ──┐│
  │            │                   here (clientId=1)            ││
  │            │                                                ││
  └────────────┼────────────────────────────────────────────────┘
               │ 4. gateway dials OUT to IBKR (TLS)
               ▼
        Interactive Brokers servers
```

**The four moving parts:**

1. **`thetagang` starts the gateway itself.** In `thetagang/thetagang.py`,
   `IBC(1045, ...)` (from `[runtime.ibc]`) spawns the IB Gateway process and
   `Watchdog(ibc, ib, ...)` supervises it — restarting it if it dies. You are
   not connecting to a gateway someone else started; the bot is the parent.
2. **The gateway is a GUI app with no screen.** IB Gateway is a Java/Swing
   application, so the container runs `Xvfb :1` (see `entrypoint.bash`) to give
   it a virtual display. IBC automates the login and dialog-clicking that a
   human would otherwise do — including `AcceptIncomingConnectionAction=accept`,
   which auto-approves the API connection so no one has to click a popup.
3. **Bot ↔ gateway is loopback.** The gateway listens on the API socket and
   `Watchdog` connects the `ib_async` client to `[runtime.watchdog] host:port`
   (`127.0.0.1:7497`). Both endpoints live in the same container, so this
   traffic never leaves it — it works under Docker's default bridge networking
   with **no `-p` port publishing required**.
4. **Gateway → IBKR is the only outbound link.** The gateway itself opens a TLS
   connection out to Interactive Brokers' servers (`jts.ini` sets
   `UseSSL=true`). This is ordinary outbound traffic; bridge NAT handles it.

### The one port invariant

Two settings must name the **same** port, or the bot can't reach the gateway:

| Setting | File | Role |
| --- | --- | --- |
| `OverrideTwsApiPort=7497` | `config.ini` (IBC) | port the gateway **listens** on |
| `[runtime.watchdog] port = 7497` | `thetagang.toml` | port the bot **dials** |

Because IBC's `OverrideTwsApiPort` pins the listening port, you use `7497` for
both paper and live — you don't have to juggle IBKR's default port scheme
(4001/4002 for Gateway, 7496/7497 for TWS). `clientId=1` identifies this API
session; if you run multiple bots against one gateway, each needs a distinct
`clientId`.

## Platform notes

The bot ↔ gateway loopback above is all you strictly need. The `docker run`
flags differ by platform only for outbound access and (optionally) exposing the
API port to your host for inspection:

- **Linux:** `--net host` shares the host's network stack — the simplest option,
  and `127.0.0.1:7497` resolves the same inside and outside the container.
- **macOS/Windows:** `--net host` is unsupported (containers run inside a Linux
  VM). Use `-p 7497:7497` to publish the API port, and if you point the bot at
  the endpoint through the host, set `[runtime.watchdog] host =
  "host.docker.internal"` in `run/thetagang.toml`.

## Already run your own gateway?

If you start IB Gateway/TWS yourself, skip IBC entirely and point ThetaGang at
it with `--without-ibc`, ensuring `[runtime.watchdog] host`/`port` and
`clientId` match your gateway's API settings. See the README's
"Running without IBC" section.
