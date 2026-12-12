Chaka Laka Client 1.3 (Fabric, Minecraft 1.21.11)
===========================================

BAUEN (GitHub): ALLE Dateien dieses Ordners ins Repository hochladen, auch den versteckten Ordner .github.
build.gradle liegt zusaetzlich als build.gradle.txt dabei - der Workflow kopiert sie automatisch, falls build.gradle fehlt.
Unter "Actions" laeuft der Build, die Jar liegt bei "Artifacts" (chaka-laka-client). Jar + Fabric API in den mods-Ordner.

BENUTZEN
  Rechts-Shift  Menue (goldenes Click-GUI, Mausrad scrollt, ">" = Einstellungen)
  O             loescht die gemerkten Spieler-Koordinaten (Tasten aenderbar unter Steuerung -> Chaka Laka Client)
  Einstellungen: config/pbil_client.properties     Makros: config/pbil_macros.txt (Name=Text, mit / = Befehl)

MODULE
  Combat    KillAura, TriggerBot, CrystalAura, AutoTotem, Surround, Hitboxes, AimAssist, AutoArmor
  Misc      AutoRespawn, AutoEat, AntiAFK, AutoClicker, LegitAutoTool, CoordSnapper, WeatherNotifier, BlockNotifier
  Donut     Netherite Finder (Ancient Debris, Standard 20 Bloecke), Spawner Notifier, Player Detection
  Base      Chunk Scanner, Sus Chunk Finder
  Chaka Laka Client  Watermark, ModuleList, Coordinates, ArmorHUD, PvPInfo, Speed (BPS), Radar, FPS Boost
  Movement  Sprint, Speed, Fly, Step, NoFall, AutoWalk, AutoJump, AirStuck, BoatFly, EntitySpeed, ElytraFly, Jesus, Sneak, Spider
  Macro     eigene Chat-Makros aus config/pbil_macros.txt
  Render    PlayerESP (3D-Hitbox, roter Chunk bis Bedrock, Koordinaten, Items ueber dem Kopf), MobESP, ItemESP, CrystalESP,
            StorageESP, SpawnerESP, BlockESP (bis Deepslate, Hoehe einstellbar), Tracers (ab Fadenkreuz), Nametags, Fullbright, Zoom,
            Glow ESP, Hole ESP, Low Health Warning, Trajectories, Pearl Trajectory, Spawner Nametag,
            Freecam (freie Kamera durch Waende, WASD/Leertaste/Shift), Freelook (nur die Kamera dreht sich)
  Visuals   Custom Crosshair, Custom Fov, Block Overlay, Target ESP, Hit Particles, Jump Circles, Particles, Target Spirit, Color Grading

NICHT DABEI (brauchen Eingriffe in den Minecraft-Renderer oder Server-Spezialwissen)
  Xray, Motion Blur (braucht einen Shader), 3D Hand/Character, Custom Glint, Hand-Module, Swing Animation, Time Changer,
  Discord/Spotify, Auto Reconnect, Name Protect, Fast Use sowie die Donut-Wirtschafts-Macros (AH Sniper usw.).


=== NEU in 1.4 ===
- Menue komplett neu: jede Kategorie hat ihre eigene Farbe, Regenbogenleiste oben, farbige Modulliste und Watermark.
- Jedes Modul hat eine TASTE: im Menue auf ">" klicken -> "Taste" -> beliebige Taste druecken.
  Backspace oder Entf loescht die Taste. Gespeichert wird automatisch.
- BlockESP: in den Einstellungen "Bloecke waehlen..." -> alle Bloecke als Symbole, anklicken = ESP zeigt sie
  (jeder Block bekommt seine eigene Farbe). Scan geht jetzt von ganz oben bis Bedrock.
- PlayerESP: roter Chunk als hohe Saeule von der Welthoehe bis Bedrock.
- Player Detection: zeigt 2 Chunks (orange + gelb) - in einem davon ist der Gegner. Dazu Chat-Meldung.
- Auto Double Tap / Auto Triple Tap (Combat): schlaegt 2x bzw. 3x schnell auf das Ziel im Fadenkreuz.
- Schematic Builder (Donut): Plaene in config/pbil_schematics/*.txt (Beispiel wird angelegt).
  Zeilen: "x y z block" oder "fill x1 y1 z1 x2 y2 z2 block". Material in die Hotbar. Kein .litematic.
- NICHT enthalten: Motion Blur (braucht Shader) und Fake Stats.

=== NEU in 1.5 ===
- Suchfeld oben im Menue: einfach tippen, Module werden gefiltert.
- HUD Stil (Kategorie Chaka Laka Client): 5 Stile (Regenbogen, Kategorie-Farben, Gold, Minimal, Neon), Hintergrund und Farbleiste an/aus.
- Auto Double Tap: Hit, Obi, Crystal, Crystal.  Auto Triple Tap: Obi, Crystal, Hit in die Luft, Obi, Crystal, Crystal.
  Auf den Block schauen, Modul per Taste anschalten (laeuft einmal ab). Obi + Crystals in die Hotbar, Schwert-Slot einstellbar.
- Schematic Builder: "1. Ecke = hier" und "2. Ecke = hier + Bereich als Plan speichern" kopiert ein Gebaeude in eine Plan-Datei.
  Dann Ursprung setzen, Modul anschalten, Material in die Hotbar - es baut von unten nach oben.
- Motion Blur: weiterhin nicht enthalten.

=== 1.5.1 === Sus Chunk Finder / Chunk Scanner zeichnen jetzt eine farbige Saeule von oben bis Bedrock um jeden gefundenen Chunk (gelb/orange/rot je nach Menge), Standard ab 4 Bloecken.

=== 1.6 ===
Schematic Builder: "Plan waehlen..." zeigt alle Plaene aus config/pbil_schematics zum Anklicken. Er baut langsam (Pause + Zufall),
dreht sich erst zum Block und setzt im naechsten Tick, nur in normaler Reichweite, und laeuft selbststaendig mit (Mitgehen).

=== 1.7 ===
- Ore Miner (Donut): laeuft/graebt zum naechsten Erz und baut es ab (Spitzhacke in die Hotbar), meidet Lava/Wasser.
- ~45 neue Module (Menue scrollt): Keystrokes, Target HUD, Biome/Direction/World Time HUD, Nether Coords, Entity Counter, Memory/Ping HUD,
  Session Stats, FPS/Ping Graph, Death Coordinates, Notifications, Module Profiles, Pearl/Projectile ESP, Arrow/Projectile Trails, Totem ESP,
  Bed/Respawn Anchor/Nether Portal ESP, Ore Highlight, Storage Labels, Dropped Item Labels, Player Direction Arrows, Waypoints, Light Level Overlay,
  Spawn Sphere, Chunk Borders, Player Skeleton, Invisible Player Indicator, Held Item ESP, Player Info, Friends/Enemies/Focus,
  Chat Timestamps/Cleaner/Message Filter/Auto GG/Auto Reply.
- Config-Dateien: pbil_filter.txt, pbil_autoreply.txt, pbil_waypoints.txt, pbil_friends.txt (im config-Ordner).

=== 1.7.1 === ESP-Fix: Linien werden jetzt am Bildschirmrand abgeschnitten statt zu verschwinden, Kasten-ESP wird auch gezeichnet, wenn Teile hinter dir liegen. Player Detection: bis 512 Bloecke (32 Chunks) + Linie zum Chunk.

=== 1.8 === ESP sauber: scharfe 1-Pixel-Linien (echte Bildschirmpixel statt dicker GUI-Pixel), PlayerESP als Viereck um den ganzen Koerper (leicht lila gefuellt), alle ESPs/Tracer lila. PlayerESP Stil 2 = 3D-Hitbox. Im Modul HUD Stil: ESP-Farbe 2 = Originalfarben.

=== 1.9 === Motion Blur (Visuals): eigener Post-Effekt mit Shader (assets/pbil_client/post_effect + shaders/post), Staerke 1-3.
Wird per Reflection eingeschaltet. Falls es nicht klappt: Meldung im Chat + Eintrag im Log (latest.log), Modul schaltet sich aus.

=== 1.9.1 === Lag-Fix: Linien werden pro Pixelzeile als ein Rechteck gezeichnet (Chunk-Saeulen kosteten vorher tausende Zeichenbefehle), Ringe der Saeulen alle 32 statt 16 Bloecke.

=== 1.10 === ESP-Farbe waehlbar (Modul HUD Stil): Lila, Bunt, Rot, Gelb, Gruen, Blau, Pink, Weiss, Cyan, Orange, Regenbogen.
Player Detection: Einstellung Bereich (2-16 Chunks): grosser Suchbereich n x n Chunks, in dem der Spieler irgendwo steht, + Linie zur Mitte.

=== 1.10.1 === Player Detection zeigt standardmaessig einen grossen Bereich (8x8 Chunks, einstellbar bis 32x32).

=== 1.11 === Player Detection (Player Bypass): riesiger lila Bereich mit halbtransparenten Waenden (Standard 16x16 Chunks), Pfeil zum Bereich bleibt auch beim Wegschauen sichtbar.
Alle ESPs/Overlays funktionieren jetzt auch in F5/F6 (3rd Person).
Render-Fehler schalten ein Modul nicht mehr ab, sondern werden einmal im Chat gemeldet (und im Log).

=== 1.12 === Menue neu: Panels pro Kategorie frei verschiebbar (Kopfzeile ziehen), einklappbar (-/+), eigenes Scrollen pro Panel,
Menue-Groesse oben links (-/+, 50%-160%), Reset-Knopf. Positionen/Groesse werden gespeichert.

=== 1.13 ===
- FARBE FUER JEDES MODUL: im Menue ">" -> Zeile "Farbe": 12 Farben (A = automatisch, ganz rechts Regenbogen). Gilt fuer alles, was das Modul zeichnet.
- Himmel: eigene Texturen (assets/minecraft/textures/environment): realistischer Mond mit allen 8 Phasen, rosa Sonne, lila/rosa Wolken.
  Sie sind immer aktiv (Mod-Ressourcen). Zum Abschalten die Dateien aus der .jar loeschen. Himmelsfarbe/Sterne lassen sich ohne Mixin nicht aendern.
- Neue Module: China Hat, Damage Indicator, Logout Spots, Player Trails, Totem Pop Counter, Crystal Counter, Arrow Counter,
  Attack Range Display, CPS Counter, Combat Timer, Combat Statistics, Cooldown HUD, Hit Sound, Potion Effects HUD, Armor Durability Warning,
  Inventory Viewer, Auto Refill, Inventory Cleaner (wirft Muell weg!), Coordinate Logger, Server Info HUD, Friend Notifications,
  Message Highlighter. Target HUD zeigt jetzt Ruestung + Items des Ziels, Pearl ESP den Werfer, Waypoints "in den Chat senden".

=== 1.14 ===
- HUD Editor: Menue oben "HUD" -> jedes HUD-Element (Keystrokes, Graphen, Inventory Viewer, Minimap, Zeilen ...) mit der Maus verschieben,
  Mausrad = Groesse. Positionen werden gespeichert. "Alles zuruecksetzen" stapelt wieder automatisch.
- Minimap (Karte von oben, Spieler als Punkte), Kill Effects (Totem/Flammen/Herzen), Menue mit Partikeln und weichem Einblenden.

=== 1.14.1 === Compile-Fix in Draw.java (Lambda-Variable color).
