# Termux bridge
In Termux:
  pkg install python -y
  mkdir -p ~/mechphone-bridge
  # copy bridge.py there, then:
  python ~/mechphone-bridge/bridge.py
It prints a token. Open MECH PHONE app (Macro Studio), paste token, set cwd e.g. ~/myhub-pro, Save.
Bridge binds 127.0.0.1:47832 only. Do not port-forward it.
RUN_COMMAND alternative: set allow-external-apps=true in ~/.termux/termux.properties, restart Termux, grant permission in Macro Studio. RUN_COMMAND is not a persistent PTY and output return is limited; bridge is the streaming/result path.
