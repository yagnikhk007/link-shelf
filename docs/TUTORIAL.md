# Link Shelf tutorial

## 1. Install the app

You need the APK from the [Releases](../../releases) page and a way to install it on the TV.

**With ADB (recommended)**

1. On the TV, turn on *Developer options* (Settings > About, press Build 7 times) and then *USB debugging* or
   *Network debugging*.
2. On your computer, with the TV on the same Wi-Fi:

   ```bash
   adb connect <tv ip>:5555
   adb install LinkShelf-vX.Y.Z.apk
   ```

   The TV may ask you to allow the computer. Choose *Always allow*.

**With a USB stick**: copy the APK to the stick, plug it into the TV, and open the file with a file manager app.
You may need to allow "install unknown apps" for that file manager.

## 2. Open Link Shelf and find its address

Open **Link Shelf** from your apps. The second line shows where to send links from:

![TV list](images/tv-list.png)

Here that is `http://192.168.1.50:8080`. Yours will show your TV's own address. A new TV starts with an empty list.

## 3. Add a link from your phone

1. Connect your phone to the **same Wi-Fi** as the TV.
2. Type the address from the TV into your phone's browser.
3. Paste a link into the first box. Give it a name in the second box if you like (otherwise the link itself is
   the name).
4. Tap **Send to TV**.

![Phone page](images/phone-page.png)

The link appears on the TV right away. You can delete a link from the same page.

Tip: add the address as a bookmark or a home-screen shortcut on your phone. It works whenever Link Shelf is open
on the TV.

## 4. Play a link

On the TV, move to a link with the arrow keys and press **OK**.

- A direct media link (`.mp4`, `.mkv`, `.m3u8`, `.mp3` and so on) plays in the built-in player:

  ![Player](images/player.png)

  OK pauses and shows the controls, left and right seek, Back returns to the list.
- Anything else (YouTube, a web page) opens in an app on the TV that can handle it. If several apps can, the TV
  asks which; choose *Always* to remember it.

**Hold OK** on a link for more options:

| Option | What it does |
|---|---|
| Play in built-in player | Streams the link in Link Shelf, even when it has no file extension |
| Open with another app | Sends it to another app on the TV |
| Delete | Removes it from the shelf |

## 5. Where the links are kept

All links are in a single file, `links.json`, in the app's private storage on the TV. Nothing is uploaded.
Uninstalling the app or clearing its data removes the list.

## Troubleshooting

**The phone page does not open.**
Link Shelf must be open on the TV screen (the page stops when you leave the app), the phone must be on the same
Wi-Fi, and the address must match what the TV shows now. A TV's address can change after a restart. Some routers
isolate Wi-Fi devices from each other ("AP isolation"); turn that off.

**"Can't play this link" or a codec error.**
The TV's video decoder could not start the stream. Very high-resolution videos (4K, 1080p at 60 fps, 10-bit)
are the usual cause on cheaper TVs. Try a lower-quality version of the link. If the error text mentions
`DECODING_FAILED` or `CodecException`, that is what happened.

**A link plays with no picture or no sound.**
The TV may not support that codec. Try *Open with another app* from the hold-OK menu.

**A YouTube link opens the wrong app.**
Choose the app you want and tap *Always*, or in the TV's settings clear the defaults for the other app.

**The link needs a login or is a web page.**
Link Shelf only plays direct media links. Use *Open with another app* with a TV browser instead.

## Security notes

- The phone page has no password. While Link Shelf is open, anyone on your home Wi-Fi who knows the address can
  add or remove links. Close the app when you are done, or do not use it on a shared network.
- The app asks for network access only to serve that page and to stream the links you play.
