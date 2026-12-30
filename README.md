# ONE4ALL

**aboasi**

A local co-op platformer for 2-8 players. Tackle 100 campaign levels and 100 Trap Party levels together, including chained challenges and multi-stage finales.

## Android

[Download ONE4ALL 2.2.1](https://github.com/Theblack5506/ONE4ALL/raw/main/android/ONE4ALL.apk) (signed test build, Android 8+)

Install the same APK on every phone. One player starts a mobile hotspot and hosts in the app. Everyone else connects to that hotspot and joins in the app.

[Android setup and build instructions](android/README.md)

![ONE4ALL worlds](android/ONE4ALL-worlds.png)

## Windows host and browser players

Turn on a phone hotspot and connect the Windows laptop and players to it.
Run Start-ONE4ALL.bat on the laptop. Keep its console open. Install Python first. The launcher needs internet
once to download aiohttp. The game itself uses only the local network.

The browser tab opened by the launcher controls the room. Keep its address
private. Players scan the QR matching the laptop Wi-Fi IPv4 address (check
ipconfig if several appear), or type that address including http:// and :8765.
Tap Join crew. The host can also join. Choose a level and start with 2–8 players.

Rotate phones sideways. Hold arrows to run and tap up to jump. On a keyboard
use A/D and Space. Hold the marked pads together until the bar fills.
Complete every relay to open the gate permanently for that level.
Moving islands appear at level 6, sparks at 10, a second relay at 16,
numbered crystals at 21, slippery blue surfaces at 26 and a third relay at 41.
Double arrows boost jumps. A full red meter means the spark is active.
A fall or hit sends you back to the first island. Everyone must
land on the last island. The host advances, restarts or returns to the lobby.

The campaign has 100 levels across ten worlds. In levels 51–100, each group
of ten has two-stage levels ending in 3 and 6, and three-stage levels ending
in 9 and 0. Bring everyone to the portal to advance automatically after two
seconds. Restart stage keeps earlier stages complete. Returning to the lobby
and selecting the level again starts it from stage one.

Levels 8, 15, 23, 31, 39, 48 and every even level from 52 through 100
link the crew in join order. Jump together.
Links turn gold near their limit and red as they pull teammates together.
Split across adjacent pads to save a checkpoint. A fall or spark returns
everyone to the last completed pair, keeping collected crystals.

Use a trusted hotspot. Allow Python through the firewall on the trusted network
if prompted. If players cannot connect, check hotspot device limits and client
isolation. Closing the console ends the room. The host browser saves the furthest level reached per campaign on this address.

## Trap Party
Choose Normal or Trap Party in the host lobby. Trap Party has 100 levels across 144 maps. The menu marks 40 chained levels and 35 multi-stage levels. Level 100 is a three-stage chained finale. Landing arms a shared trap. Watch the yellow timer.
Lightning marks collapsing floors, triangles mark spikes and arrows push
you right. Jump before the timer empties or wait for the trap to reset.
A door marked FREE is a decoy. Relays save checkpoints.

Turn on Extra pranks in the Trap Party lobby for an additional trick on each
stage. The rotating set includes a boulder, advancing wall, hidden bridge,
punching gloves, a retreating island, player swaps and a false finish.

## Crew and controls

Choose a name, hat and costume before joining. Ready signals the host without
preventing a start. The host can remove a player in the lobby or pause during
play. Reconnecting from the same tab within 30 seconds restores the seat
if it is still free. Linked players rejoin at the tail. Switching levels or
restarting resets positions. Browser storage is local to the device and URL.

Use Full for fullscreen, Emote or Q to react, and ACT or E for context actions.
On chained maps, stand on solid ground and press PULL or E to rescue an
adjacent teammate who is falling below you. In Adventure and Arcade, jump
onto a stationary player to stack. Press ACT near a player to grab them, face
the desired direction and press again to throw. Jump to escape a grab.

Music opens a local audio picker and loops the chosen file on that device.
Tap again to pause. FX selects an optional audio file containing a short jump
at the start and a pickup at one second. No audio files are bundled.
Vibration and fullscreen depend on browser support.

## Chaos Adventure

30 scrolling stages. Push the marked object to the target from its left.
Two people need to push an anvil at the same time. Balls roll farther than
crates. Cross as a crew. Every tenth stage has a guardian near the exit.
Dodge its shots and use ACT in the final four islands to fire back.
On gravity stages the countdown warns you when the active surface changes.
Watch the colored dots on the top bar to find teammates off screen.

## Arcade

- Race rewards the first player to land on the final island.
- Survival eliminates players hit by fireballs. Last player standing wins.
- Infection gives runners 60 seconds to avoid green players. Tags spread
  after a three-second head start.
- Chaos changes movement rules every 15 seconds on a long race course.
- Team Battle splits the crew into Mint and Rose. Collect all three keys
  for your side by landing on their platforms, then reach the gate.
- Endless builds another route each time everyone finishes.

## Local checks

Run python -B check.py for the two original campaigns. The additional scripts
check_arcade.py, check_traps.py, check_room.py and check_social.py exercise
game rules and multiplayer. check_browser.py uses Windows Edge headlessly
with a temporary profile and a local test room.

## Third-party software

QR codes use [Segno 1.6.6](segno/LICENSE).
