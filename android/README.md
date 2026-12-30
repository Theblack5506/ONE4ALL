# ONE4ALL for Android

Install ONE4ALL.apk on every phone. This is a locally signed test build for
Android 8 or newer. The Android app uses native Canvas drawing and TCP.
Both the host and guests play in the app. No PC or browser is needed.

1. Turn on a password-protected mobile hotspot on the host phone.
2. Set your name and choose a suit, then tap Host game. The host is player 1.
3. Connect each guest to the hotspot, even if Android reports no internet.
   In ONE4ALL, tap Join game and enter the six digits shown by the host.
4. If automatic gateway detection fails, also enter the host IP shown in
   the lobby that matches the guest's Wi-Fi gateway.
5. The host chooses a campaign and taps the level title for the complete
   list. Start requires 2 to 8 players. Ready is a signal, not a lock.

Keep the host app open. Switching apps pauses the match. Closing the room
disconnects everyone. If a guest disconnects, return to the lobby and rejoin.
Phones that block access to the hotspot owner can use a shared trusted Wi-Fi
network and the host's Wi-Fi IP instead. Traffic is local and unencrypted on
TCP 47861. Do not forward the port. Desktop rooms use a different protocol.

Hold a direction while tapping Jump. Stand on glowing switches together,
collect the crystals and reach the exit. Use PULL to rescue a falling teammate.
In Adventure, ACT grabs or throws a teammate and fires near bosses. Push
objects from the left. A 2x anvil needs two people. Tap Pause to restart
or return to the lobby. Android saves level selections separately from PC.

## Version 2.2 world finales

Install the same 2.2 APK on the host and every guest. Every tenth level
is marked FINALE in the level picker. Normal and Trap Party keep their
existing stages and add a final linked trial to levels 10, 20, ... 100.
Worlds get longer trials and shorter green windows. Wait outside the red
pulse gates and run as soon as GO appears. Let the crew catch up at flags.
Restart retries the current stage. Returning to the lobby restarts the level.

Adventure levels 10, 20 and 30 feature guardians with crew-scaled health.
The health bar turns red at half health and attacks speed up. When the
guardian flashes grey after a hit it briefly blocks further damage.

## Version 2.1 environments

Normal and Trap Party change scenery every ten levels, starting with Nature,
then Sunset Canyon, Frost Valley, Moon Garden, Coral Coast, Cherry Hills,
Clockwork City, Crystal Caverns, Ember Peaks and Aurora Sky. Adventure uses
the first three worlds. Each arcade mode has a fixed backdrop. Scenery
does not change physics. Light blue ice, mint controls and red traps keep
their gameplay meanings.

## Version 2 campaign rooms

Install this version on the host and guests. It uses the same signing key and
package name as the earlier local build, but the new room protocol requires
all devices to update. The desktop version is unchanged.

Normal and Trap Party each have 100 levels. The 294 playable stages combine
17 kinds of rooms. The dots above the controls show where teammates are.
Pass a flag with the whole crew to save a checkpoint. Chained crews respawn
together. Collect the three gold crystals and meet at the exit.

- Hold the numbered switches until the bridge locks in place.
- Push the crate from the left with the number of players printed on it.
- Board the lift with two players. It returns for anyone left behind.
- In Split Passage, take the high switch or, with four or more players,
  press three teammates against the lower wall to reveal the tunnel.
- In Switchback, climb right, left, right to start the return lift.
- Use ACT beside cracked yellow walls. Jump to swim in flooded rooms.
- Watch the timed warning strip before spikes rise or the floor breaks.
- The host can enable extra pranks before starting Trap Party.

## Building

Run python -B build.py in this folder on Windows using the desktop game's
Python environment. Set ANDROID_SDK_ROOT to your SDK folder and BUILD_JDK to your JDK folder.
Enter a private signing password when prompted or set ONE4ALL_STORE_PASS.
Keep the same key and password for updates. Requires Android platform 35 and build-tools 35.0.0. The build
exports the maps, compiles Java, runs Smoke, packages the sprites and verifies
the APK. Keep local-debug.jks private for future updates. Only the APK needs
to be copied to the phones. The optional art.py refreshes the sprite sheets
from the desktop renderer at build time.
