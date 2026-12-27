# Reolink Doorbell Intercom

<p align="center">
  <img src="docs/banner.png" alt="Reolink Doorbell Intercom: turns a Kiosk Satellite wall panel into an intercom for your Reolink video doorbell" width="100%">
</p>

A [Kiosk Satellite](https://kiosksatellite.com) plugin that turns a wall panel into an intercom for a Reolink video doorbell. When someone presses the button, the panel rings instantly and shows the doorbell's live video. You can listen in, and you can talk to the door.

The plugin talks to the doorbell directly on your own network. It needs no Home Assistant, go2rtc, Scrypted, cloud account or other server in between. Home Assistant only comes in when a quick action controls it or shows its state.

| Ringing | In a call | Landscape |
|:---:|:---:|:---:|
| <img src="docs/screenshot-ringing.jpg" alt="The call screen while it rings: the doorbell's live video, a Lights and a Front door card, and Answer, Speaker and Hang up" width="220"> | <img src="docs/screenshot-in-call.jpg" alt="In a call: Microphone active, the cards, the volume slider, and Microphone, Speaker and End call" width="220"> | <img src="docs/screenshot-landscape.jpg" alt="The call screen on a landscape tablet: the video, with the cards above the controls on the right" width="352"> |

| Small square screen, ringing | Small square screen, in a call |
|:---:|:---:|
| <img src="docs/screenshot-square-ringing.jpg" alt="On a small square screen: the video fills the screen, with the cards as round buttons above Answer, Speaker and Hang up" width="240"> | <img src="docs/screenshot-square-call.jpg" alt="In a call on a small square screen: the controls have faded out, leaving the video and Microphone active" width="240"> |

*The picture is blurred on purpose.*

*Not affiliated with or endorsed by Reolink or the Kiosk Satellite project. Reolink is a trademark of its owner.*

## Features

- **Instant ring.** The plugin keeps a connection open to the doorbell, so a press reaches the panel without delay. It wakes the screen, closes the screensaver, plays a soft chime and opens a full-screen call screen. Only the button rings: motion and person detection never do.
- **Live video.** H.264 straight from the doorbell, decoded in hardware. The plugin asks for the picture the way the Reolink app does, and the doorbell answers with a fresh keyframe at once: on a wall panel the first picture shows about 0.4 s after the press.
- **Listen, then answer.**
  - **Speaker** plays the sound at the door, with a volume slider on screen, since most panels have no volume buttons.
  - **Answer** opens the microphone so you can talk to the door. Your voice reaches the door in about 1 second, the same way the Reolink app talks.
  - During a call, **Microphone** and **Speaker** turn each side on and off, and **End call** hangs up.
- **Closes by itself** when nobody answers. A ring around **Hang up** shows the time left. A touch starts the time over, and Speaker or Answer stop it.
- **Open it any time** to look outside. Add the **Open** action to the kiosk menu, a gesture or Home Assistant. Opened by hand, it stays open until you close it.
- **A Doorbell view** in Kiosk Satellite's navigation. Place it in **Settings > Navigation** or add it to Quick Controls. While it is on screen, it shows the live picture with your cards and call buttons; swiping away ends the call.
- **Quick actions on the call screen.** Cards above the call buttons, styled like Home Assistant's tiles or as round buttons. Each runs an action you pick with the same chooser as Gestures: a Home Assistant service or script, such as opening the door through a relay or toggling the lights, or anything else a gesture can do on the panel, such as opening a dashboard view. A card can also show the live state of a Home Assistant entity, such as a light or a lock. A card for a door or gate can ask to be held, so it never runs by accident.
- **Your own call buttons.** Put the call buttons in the order you like, add your own, such as *Open door* next to *End call*, or leave Answer and Speaker out for a screen that only shows who is there. Buttons and cards can show only while it rings, or only in a call; they slide into place when that changes.
- **Pauses the music** if you like: at the ring, or once you listen or talk, and resumes it afterwards.
- **Check button** on the settings page. It tests the address, the login, video and talking with your settings, and whether this device can play the video, and says what to fix.
- **English and Dutch** for the call screen and messages.

## Requirements

| | |
|---|---|
| **Doorbell** | A Reolink video doorbell on your local network, reachable from the panel. Tested with the **Reolink Video Doorbell PoE**, firmware v3.0.0.6460. Other Reolink doorbells that offer RTSP should work, but have not been tested. The **Video Doorbell WiFi Gen 2** has been reported to work with **Video** set to *Sub*. Its main stream is H.265, which the plugin plays on devices with an H.265 decoder; **Check** says when a device has none. |
| **On the doorbell** | **RTSP** turned on, and preferably **ONVIF** too. In the Reolink app, go to Settings > Network > Advanced > Server Settings. Video and talking go over Reolink's own protocol (Baichuan, port 9000); RTSP and ONVIF are the fallbacks for doorbells that refuse that, and the **Check** button uses RTSP. A doorbell without Baichuan, such as the Video Doorbell WiFi Gen 2, needs ONVIF for its button presses. The doorbell must be a *local device*, not an *account device*. |
| **Panel** | Kiosk Satellite **2026.12.29** or newer, Android 8.0 or newer, with a microphone and a speaker. Tested on an RK3576 Android 14 panel. |

The cards need Kiosk Satellite's own Home Assistant connection (Settings > Home Assistant); the rest of the plugin works without it.

**A doorbell connected to a Reolink NVR or Home Hub** works too: enter the NVR's or Home Hub's address and its login, and set **Channel** to the doorbell's channel as the Reolink app shows it. A Video Doorbell WiFi Gen 2 behind a Home Hub has been reported to work, with **Video over** set to *RTSP*; the Reolink app does not show the channel there, so try 1, 2, 3 and so on.

**On a device without a screen**, such as an Echo Dot running Kiosk Satellite, the plugin plays only the chime on a press: no call screen, video or talking. **Ring on this device**, **Play a chime**, **Chime volume**, *Last ring* and the *Doorbell pressed* trigger work as on a panel, so the Dot can ring along with the panels and be silenced the same way. **Check** tests only the button presses there. The video, talk and card settings can be ignored on such a device.

## Installation

### Community Plugins (Recommended)

Reolink Doorbell Intercom is listed in [Community Plugins](https://kiosksatellite.com/plugins/). Use the button below to open it in your Kiosk Satellite and install it.

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=patrick11994/ks-reolink-doorbell-intercom)

Or search for `Reolink Doorbell Intercom` in **Settings > Plugin Manager > Browse plugins** in Kiosk Satellite.

### Manual

1. Open **Settings > Plugin Manager** in Kiosk Satellite and turn on **Enable Plugins**.
2. Choose **Add plugin**, paste `https://github.com/patrick11994/ks-reolink-doorbell-intercom` and choose **Preview**.
3. Review the plugin and choose **Trust and install**.

## Setup

1. In the Reolink app, create a **separate user** for the panel under **User management**. A normal (non-admin) user is enough for button presses, video and talking. If the app shows **Share Device** instead of User management, use the doorbell's own login: **admin** and the doorbell's password. A Share Device login does not work.
2. Enable the plugin, and fill in **Doorbell address**, **Username** and **Password**.
3. Press **Check**. It should say that button presses, video and talking all work. If not, it tells you what to change.
4. Optional: under **Actions**, open **Open** and turn on **Show in kiosk menu**. You can then look outside from the menu.
5. Optional: under **Gestures**, use the **Doorbell pressed** trigger to run something on every ring, such as showing a Home Assistant view.
6. Optional: under **Call buttons** and **Cards**, add the buttons and states you want on the call screen. See [Call buttons](#call-buttons) and [Cards](#cards).

## Settings

| Group | Setting | What it does | Default |
|---|---|---|---|
| Doorbell | **Doorbell address** | IP address or hostname of the doorbell, or of the NVR it is connected to | |
| Doorbell | **Username** / **Password** | A Reolink user on the doorbell. The password is stored as a masked secret. | |
| Doorbell | **Channel** | Only for a doorbell connected to a Reolink NVR or Home Hub: its channel there, as the Reolink app shows it (or try 1, 2, 3 and so on) | 1 |
| Doorbell | **Name** | Shown at the top of the call screen. Empty shows *Front door*. | empty |
| Doorbell | **Check the doorbell** | Tests button presses, video and talking with your settings, and whether this device can play the video | |
| Ringing | **Ring on this device** | Off: a press plays no chime, does not wake the screen and does not open the call screen here; Last ring and the *Doorbell pressed* trigger still follow presses. Also a switch in Home Assistant, see [In Home Assistant](#in-home-assistant). | on |
| Ringing | **Play a chime** | A chime when the button is pressed | on |
| Ringing | **Chime volume** | How loud the chime itself is, 5 to 100. 40 is a soft chime. | 40 |
| Ringing | **Chime sound** | Which Android volume the chime follows: *Notifications*, *Media* or *Alarm* | Notifications |
| Ringing | **Chime tune** | *Ding-dong*, *Soft two-tone*, *Soft melody*, *Single tone*, *Three-tone*, *Westminster*, *Bell*, *Marimba*, *Wind chimes*, *Music box*, *Vibraphone*, *Harp*, *Glass*, *Cuckoo*, *Knock*, *Electric bell*, *Soft swell* or *Tubular bells*. Soft two-tone, Soft melody, Single tone and Soft swell are low and fade out slowly, for a calmer ring. | Ding-dong |
| Ringing | **Chime repeats** | *Once*, *Twice* or *3 times*, one right after the other. Speaker or Answer stops it. | Once |
| Ringing | **Pause music** | *Off*, *At the ring* or *At Speaker or Answer*. Pauses the kiosk's music during a call and resumes it when the call screen closes, but only music that was playing. Opened by hand, it pauses once Speaker or Microphone is on. | Off |
| Ringing | **Wake the screen** | Turns the screen on and closes the screensaver on a ring | on |
| Ringing | **Restore the screen** | *When not answered*, *Always* or *Never*. After a ring woke the screen, turns it off again or starts the screensaver again once the call screen closes, whichever it was doing before. The dashboard stays as it was. *When not answered* skips this when someone pressed Speaker or Answer. | When not answered |
| Ringing | **Start with the speaker on** | A ring opens the call with the door's sound on and your microphone off, instead of the ring screen. Turning the microphone on answers it. Until then, it closes after **Close the viewer after**, as a ring does. | off |
| Ringing | **Close the viewer after** | 30 seconds to 5 minutes, or Off. Counts only while it rings untouched. | 1 minute |
| Ringing | **End a call after** | 5, 10 or 30 minutes, or Off. Counts from Answer, Speaker or opening it by hand, so a forgotten call does not keep the room on the line. | 10 minutes |
| Video and audio | **Video** | *Main* (sharp; 2560×1920 on a Video Doorbell PoE) or *Sub* (light; 640×480 there). Pick Sub if the picture stays black. | Main |
| Video and audio | **Call volume** | How loud the doorbell plays on the panel. The slider on the call screen changes it too. | 70 |
| Video and audio | **Talk mode** | *Hands free* keeps the microphone open during a call. *Push to talk* sends your voice only while you hold the microphone button, and turns the door's sound down meanwhile, so the door cannot hear itself. | Hands free |
| Video and audio | **Language** | Automatic (the panel's Android language), or one of the [translations](#translations) | Automatic |
| Call screen | **Call buttons** | The round buttons at the bottom of the call screen, in their order. See [Call buttons](#call-buttons). | Answer, Speaker, Hang up |
| Call screen | **Cards** | Cards on the call screen. See [Cards](#cards). | none |
| Call screen | **Landscape column** | On a landscape screen, where the buttons and cards sit in the columns beside the picture: *At the bottom*, *Centred* or *At the top* | At the bottom |
| Advanced | **Button presses over** | *Automatic* (Baichuan, and ONVIF if the doorbell refuses it), *Baichuan* or *ONVIF*. ONVIF is for doorbells without Reolink's own protocol, such as the Video Doorbell WiFi Gen 2. | Automatic |
| Advanced | **Video over** | *Automatic* (Baichuan, and RTSP if Baichuan fails before the first picture), *Baichuan* or *RTSP* | Automatic |
| Advanced | **Talk over** | *Automatic* (Baichuan, and ONVIF if the doorbell refuses it), *Baichuan* (about 1 s to the door, 16 kHz) or *ONVIF* (about 2 s, 8 kHz) | Automatic |
| Advanced | **Microphone** | Automatic, or a fixed Android microphone source: Camcorder, Voice communication, Microphone, Voice recognition or Unprocessed | Automatic |
| Advanced | **Microphone sample rate** | Automatic (16000 Hz, then 48000 Hz, then 8000 Hz), or one fixed rate | Automatic |
| Advanced | **Android call mode** | Switches Android to call mode on the loudspeaker during a call, which most devices need for echo cancelling | on |
| Advanced | **RTSP port**, **ONVIF port**, **Baichuan port** | Only if the doorbell uses other ports than the usual ones: RTSP for video over RTSP and talking over ONVIF, ONVIF for button presses over ONVIF, Baichuan (the media port in Reolink's settings) for the rest | 554, 8000, 9000 |

**Actions:**

| Action | What it does | Dashboard link |
|---|---|---|
| **Open** | Opens the call screen without a ring | `ks://plugin/reolink-doorbell/show` |
| **Test ring** | Does what a real press does | `ks://plugin/reolink-doorbell/testRing` |
| **Close** | Closes the call screen | `ks://plugin/reolink-doorbell/dismiss` |

Point a Home Assistant dashboard button's tap action at a dashboard link to run the action on the panel that shows the dashboard, for example a button that opens the call screen to look outside. Dashboard links need Kiosk Satellite 2026.11.16 or newer.

### In Home Assistant

With Kiosk Satellite's ESPHome connection, each panel shows these next to its other entities in Home Assistant. Each one is the same as the setting: changing it in Home Assistant changes the setting, and the other way round.

| Entity | Type |
|---|---|
| **Ring on this device** | Switch. Off: the panel stays dark and silent on a press, for example in a bedroom while someone sleeps |
| **Play a chime** | Switch |
| **Wake the screen** | Switch |
| **Chime volume** | Number, 5 to 100 |
| **Last ring** | When the doorbell last rang, also while ringing is off |
| **Doorbell connection** | Whether the panel is connected to the doorbell |

With **Play a chime** and **Wake the screen** off, the call screen still opens, quietly; with **Ring on this device** off, it does not.

**Triggers**, for Gestures:

| Trigger | When |
|---|---|
| **Doorbell pressed** | Someone presses the doorbell |
| **Call screen opened** | The call screen opens, after a ring or by hand |
| **Call screen closed** | The call screen closes, however it closes |
| **Answered** | Someone answers a ring: Answer, or the first hold of Talk |
| **Missed ring** | A ring closes by itself after **Close the viewer after**, without anyone pressing Speaker or Answer |

### Call buttons

The list starts with the call screen's own three buttons: **Answer / Microphone** (Answer while it rings, the microphone in a call), **Speaker** and **Hang up / End call**. Move them to put them in another order, and press **Add button** for one of your own, with these fields:

| Field | What it does |
|---|---|
| **Label** | Shown below the button |
| **Icon** | Any Material Design icon. Empty follows the State, if there is one. |
| **State** | A Home Assistant entity, such as `lock.front_door` or `cover.gate`. Optional: the button then takes its state's colour, as cards do (below), and its own colour while the state has none. |
| **Action** | What a tap does, picked with the same chooser as Gestures |
| **Button colour** | The button's colour |
| **Show** | *Always*, *While ringing* or *In a call* (which counts listening with Speaker too) |
| **Prevent accidental taps** | The action needs more than a tap, for a door or a gate. **Confirm style** picks how: *Hold to run* (hold the button for a moment), *Ask to confirm* (a question with Cancel and Run, which guests understand at once; **Question** sets its text, such as *Open the gate?*) or *Double tap* (tap it twice) |

Leave out Answer and Speaker for a screen that only shows who is at the door. Without Hang up, a small close button shows in the top corner instead, with the countdown of **Close the viewer after** around it. When there are more buttons than fit, they get smaller first; only then does their row (or, in landscape, their part of the column) scroll.

### Cards

Each card has these fields. It needs an action, an entity or both.

| Field | What it does |
|---|---|
| **Label** | The card's name. Empty uses the entity's name. |
| **Icon** | Any Material Design icon. Empty follows the entity and its state, the way Home Assistant shows it. |
| **State** | A Home Assistant entity whose live state the card shows, such as `light.porch`, `lock.front_door` or `alarm_control_panel.home`. Optional. |
| **Action** | What a tap does, picked with the same chooser as Gestures: a Home Assistant service, script or automation, a dashboard view, and the rest. Optional: without one, the card only shows the state. |
| **Prevent accidental taps** | The action needs more than a tap, for a door or a gate. **Confirm style** picks how: *Hold to run* (hold the card for a moment), *Ask to confirm* (a question with Cancel and Run, which guests understand at once; **Question** sets its text, such as *Open the gate?*) or *Double tap* (tap it twice) |
| **Style** | *Tile* shows the label and the state. *Button* is round, like the call buttons, with the label below it. |
| **Colour** | *Follow the state* (below), or *Fixed colour* with a colour you pick |
| **Show** | *Always*, *While ringing* or *In a call* (which counts listening with Speaker too) |

The card's colour follows the state the way Home Assistant does: a light that is on is amber, a locked lock or an armed alarm green, an unlocked lock or a triggered alarm red, and a state that is changing orange. An entity that Home Assistant does not have, or that is unreachable, shows dimmed as *Unavailable*, never as off. In portrait the cards sit above the call buttons, tiles two to a row and Button-style cards after them; more than fit scroll, so the picture keeps its size. In landscape they go above the call buttons too when the screen is tall enough, which gives the picture more room, and get their own column on the left otherwise. On a small, nearly square screen, such as an NSPanel Pro, the picture fills the screen and the cards become a row of round buttons: an active state fills the button, an inactive one is a ring. During a call there, all controls fade out a second after you answer, as in a video call app; tap the screen to bring them back.

## Good to know

- **Talking has a delay of about 1 second.** The plugin talks the way the Reolink app does, over Reolink's own protocol, in 16 kHz audio: measured at the door, your voice arrives 1.05 s after the panel sends it. Over the ONVIF backchannel (the **Talk over** setting, or the fallback) the doorbell itself holds about 2.1 s of audio before it plays it, and the sound is 8 kHz telephone quality. A *Microphone active* label reminds you while the microphone is on.
- **The doorbell's speaker stays free until you talk.** Over Baichuan, the plugin opens talk only while the microphone is on, so the doorbell plays its own ring tone in full, and a Quick Reply from Home Assistant or a card works while the panel rings. Over ONVIF, talk opens at the ring, because the doorbell drops audio until its 2-second buffer has filled.
- **Echo.** The doorbell's sound plays as call audio, in Android's call mode on the loudspeaker, and Android's echo canceller is attached to the microphone where the device has one. That keeps the panel's own speaker out of the microphone on most devices. Echo cancelling usually works best with **Microphone** set to *Voice communication*. If a visitor hears themselves, try that, turn the **Call volume** down, or set **Talk mode** to *Push to talk*. On an Echo Show, the Show's own echo cancelling is made for its wake word, and push to talk works best.
- **The wake word** pauses during a call. While the doorbell's sound plays or the microphone is on, the plugin mutes Kiosk Satellite's wake word, so the door cannot trigger the assistant, and then unmutes it afterwards. A wake word you muted yourself stays muted.
- **Cards follow their entities only while the call screen is open**, through Kiosk Satellite's own Home Assistant connection, so the plugin never sees your Home Assistant address or token. When a card runs a Home Assistant service, Kiosk Satellite shows its own confirmation toast, as it does for gestures; the *Gesture actions* entry under Device > User Interface > Show system toast notifications turns those off, for gestures too.
- **Which microphone.** Panels differ in which Android microphone source really works; on an RK3576 panel only *Camcorder* does. **Automatic** uses the first source that opens, Camcorder first, and keeps it for the whole call. If the door does not hear you, pick another one under **Microphone**. If the door hears loud noise instead of you, try another **Microphone sample rate**: on an Echo Show, 48000 Hz gives noise and 16000 Hz is clean.

## Privacy and security

- **Nothing leaves your network.** The plugin connects only to the doorbell, on three ports: 9000 (button presses, video and sound, and talking), 554 (RTSP and the ONVIF audio backchannel, when the plugin falls back to them, and for the Check button) and 8000 (button presses over ONVIF, for doorbells without Baichuan), or the ports set under **RTSP port**, **ONVIF port** and **Baichuan port**. It has no analytics, and it contacts no other service. The optional cards read the entities you pick and run the actions you pick through Kiosk Satellite's own Home Assistant connection; the plugin never gets its address or token.
- **The doorbell password** is stored as a Kiosk Satellite secret setting. Plugin Manager and Remote Admin mask it. Use a separate, non-admin Reolink user for the panel.
- **The connections are not encrypted.** Reolink's local protocols are not, so keep the doorbell and the panel on a trusted network.
- **The microphone** is only on during a call. In *Hands free* it is on while the call screen shows **Microphone** as on. In *Push to talk* it stays open (muted) from the first hold until the call ends, so the next hold starts at once and Android may show its microphone indicator meanwhile; your voice is only sent while you hold the button. Every call ends after **End a call after**. Nothing is recorded or stored.
- **What the doorbell sends is size-limited.** The plugin runs inside Kiosk Satellite, so it caps every answer, header line, video frame and push, and refuses XML with a DOCTYPE. A broken or hostile device on the network cannot take the app down.
- **The plugin runs inside Kiosk Satellite** with its permissions, like every plugin. Review the code before you trust it.

## Troubleshooting

| What you see | What to check |
|---|---|
| **Check** says it cannot reach the doorbell | The address, and that the panel and the doorbell are on the same network |
| **Check** says the username or password is refused | Try the same user in the Reolink app |
| **Check** says video does not work | Turn on RTSP in the Reolink app's Server Settings |
| **Check** says this device cannot play the main stream | Set **Video** to *Sub (light)*. Some devices, such as the Echo Show 5 and 8, cannot play the doorbell's full picture, and some cannot play H.265, which the Video Doorbell WiFi Gen 2's main stream is |
| **Check** says video only comes over RTSP | Set **Video over** to *RTSP*, so the picture does not wait for Baichuan first |
| A doorbell behind an NVR does not ring | Check **Channel**. The Logs say on which channel a press came in (*events: a doorbell press on channel …*) |
| The picture takes about a second to show | The plugin fell back to RTSP. The Logs say so (*video: falling back to RTSP*). |
| **Check** says there is no talk channel | Turn on ONVIF in the Reolink app's Server Settings |
| The door hears you about 2 seconds late | The doorbell refused Baichuan talk and the plugin fell back to ONVIF. The Logs say so (*talk: falling back to the ONVIF backchannel*). |
| The call screen stays on *Connecting to the doorbell…* | Run **Check**. Then look at Kiosk Satellite's **Logs** (in the settings or in Remote Admin). The plugin writes what failed there. |
| The door does not hear you | Try another source under **Microphone**, and check that Kiosk Satellite has the microphone permission |
| The door hears noise instead of your voice | Try another **Microphone sample rate**. The Logs show which source and rate a call used (*microphone: live, …*). |
| The door hears itself (echo or a feedback loop) | Set **Microphone** to *Voice communication*, and keep **Android call mode** on |
| The door hears itself even with *Voice communication* | Lower the **Call volume**, or set **Talk mode** to *Push to talk* |
| Sound or the microphone stops working in a call | Turn off **Android call mode** |
| The chime is too quiet | Raise **Chime volume**. If it is still quiet, set **Chime sound** to *Media*, the volume most tablets show, or to *Alarm*. |
| The picture stays black, but sound works | Try **Video** set to *Sub*. If it stays black, the Logs' *video decoder:* lines name the decoder, what the stream declares and where decoding failed: please add them to an issue. |
| A card shows *Unavailable* | Check Kiosk Satellite's Home Assistant connection, and that the entity still exists |
| A card does nothing | Check its **Action**. The Logs say what happened (*card: … failed: …*). |
| You hear nothing with Speaker on | Raise the slider on the call screen. It sets Android's call volume, which is separate from the media volume. Where Android does not let that change (the Logs then say *played by the plugin*), the plugin sets the level itself. |

## Translations

The call screen, the messages, the readings and the Check button's results can be translated, and more languages are welcome.

<!-- translations -->

| Language | Translated | Out of date | File |
| --- | --- | --- | --- |
| Nederlands | 100% (96 of 96) | – | [`nl.properties`](https://github.com/patrick11994/ks-reolink-doorbell-intercom/blob/main/assets/i18n/nl.properties) |
| Português (Brasil) | 92% (89 of 96) | – | [`pt-BR.properties`](https://github.com/patrick11994/ks-reolink-doorbell-intercom/blob/main/assets/i18n/pt-BR.properties) |
| Português (Portugal) | 100% (96 of 96) | – | [`pt-PT.properties`](https://github.com/patrick11994/ks-reolink-doorbell-intercom/blob/main/assets/i18n/pt-PT.properties) |
| Deutsch | 73% (71 of 96) | – | [`de.properties`](https://github.com/patrick11994/ks-reolink-doorbell-intercom/blob/main/assets/i18n/de.properties) |
| Français | 92% (89 of 96) | – | [`fr.properties`](https://github.com/patrick11994/ks-reolink-doorbell-intercom/blob/main/assets/i18n/fr.properties) |
| Hrvatski | 85% (82 of 96) | – | [`hr.properties`](https://github.com/patrick11994/ks-reolink-doorbell-intercom/blob/main/assets/i18n/hr.properties) |
| Italiano | 86% (83 of 96) | – | [`it.properties`](https://github.com/patrick11994/ks-reolink-doorbell-intercom/blob/main/assets/i18n/it.properties) |
| Polski | 92% (89 of 96) | – | [`pl.properties`](https://github.com/patrick11994/ks-reolink-doorbell-intercom/blob/main/assets/i18n/pl.properties) |
| Español | 92% (89 of 96) | – | [`es.properties`](https://github.com/patrick11994/ks-reolink-doorbell-intercom/blob/main/assets/i18n/es.properties) |
| 中文（中国大陆） | 92% (89 of 96) | – | [`zh-CN.properties`](https://github.com/patrick11994/ks-reolink-doorbell-intercom/blob/main/assets/i18n/zh-CN.properties) |

<!-- /translations -->

**The easiest way is the [translation page](https://patrick11994.github.io/ks-reolink-doorbell-intercom/translate.html).** Pick a language, or start a new one, and translate the texts in your browser: it shows what each text is for, what still needs work, and warns when a `{placeholder}` goes missing. When you're done, it copies the result for a translation issue, or saves it as a file. Nothing is uploaded until you post the issue.

You can also edit a file by hand. **To improve a language** in the table: open its file. Each line starting with `# TODO` still needs work: a missing text (remove `# TODO `, then translate after the `=`), or a text whose English changed (fix the line below it, then remove the `# TODO update` line).

**To add a language:** copy [`en.properties`](assets/i18n/en.properties) to a file named after the language code, such as `de.properties` for German, and translate everything after each `=`.

Either way, keep the words in braces, such as `{name}`, exactly as they are: the plugin fills them in. Then [open a translation issue](https://github.com/patrick11994/ks-reolink-doorbell-intercom/issues/new?template=translation.yml) with the file attached. GitHub does not accept `.properties` files, so rename it to `.txt` first, such as `de.properties.txt`. The translation comes in the next release.

Texts a translation leaves out show in English. With **Language** on *Automatic*, the plugin follows the panel's Android language: a file for the language and region first (`pt-BR`), then the language (`pt`), then English. The settings page itself stays in English: Kiosk Satellite shows plugin settings as they are written.

## Building

You need JDK 17 or newer, Python 3 and an Android SDK with a platform and build-tools. Set `JAVA_HOME` and `ANDROID_HOME`.

```sh
python3 tools/test.py     # unit tests, with a fake doorbell
python3 tools/build.py    # dist/reolink-doorbell-<version>.zip
```

To test a local build, install the ZIP through **Plugin Manager > Developer Tools > Install from ZIP**.

Releases are immutable, so a release is never published by hand. The GitHub Actions workflow builds it from the tag and publishes it last:

1. Create a draft release with its notes: `gh release create vX.Y.Z --draft --target main --notes-file notes.md`
2. Push the tag: `git tag vX.Y.Z && git push origin vX.Y.Z`
3. The workflow tests, builds with the tag as the version, attaches the files to the draft and publishes it.

If the workflow fails, the draft stays. Fix the cause and run it again with `gh workflow run build.yml --ref vX.Y.Z`. Do not publish the draft yourself: once a tag has been on a published immutable release, it can never take files again.

## Credits

- Plugin SDK, template and build tools: [Kiosk Satellite plugin template](https://github.com/jxlarrea/kiosk-satellite-plugins) (Apache-2.0)
- Reolink's Baichuan protocol, for the button presses, was learned from [reolink_aio](https://github.com/starkillerOG/reolink_aio) (MIT). The plugin reimplements it and copies no code.
- Talking over Baichuan was first learned from [neolink](https://github.com/QuantumEntangledAndy/neolink) (AGPL-3.0); the exact audio format the doorbell wants was then checked against the Reolink app's own traffic. No code was copied.
- Doorbells behind an NVR: the message layout for streams through a recorder was learned from [reostream](https://github.com/VoltTech21/reostream)'s protocol notes (AGPL-3.0), with neolink. No code was copied.
- Talking over the ONVIF audio backchannel follows the approach of [Scrypted](https://github.com/koush/scrypted)'s Reolink and ONVIF plugins. No code was copied.
- The interface follows ideas from [UniFi Protect Doorbell](https://github.com/mark-andrew/kiosk-satellite-unifi-doorbell) and [Kiosk Phone](https://github.com/mpjanofsky/kiosk-phone).

Built with a lot of help from Claude.

## License

[Apache-2.0](LICENSE). See [NOTICE](NOTICE).
