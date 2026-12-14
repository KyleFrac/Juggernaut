# Juggernaut

Paper 1.21+ plugin (Java 21). Replaces the Skript version: no Skript or bossbar addon needed.

## Build the jar
Without installing anything: create a GitHub repository, upload everything in this folder
(including the hidden `.github` folder), open the Actions tab, and download `Juggernaut-jar`
from the finished run. Unzip it to get the jar.

With Java 21 and Maven installed: `mvn package`, then take the jar from `target/`.

## Install
Delete the old .sk file, put the jar in `plugins/`, restart.

## Commands (permission: juggernaut.admin, default op; alias /jug)
    /juggernaut select <player>
    /juggernaut start [time]      e.g. 30m, 2h, 1h30m
    /juggernaut end
    /juggernaut unselect
    /juggernaut status
    /juggernaut settings          in-game menu
    /juggernaut reload            after editing config.yml
