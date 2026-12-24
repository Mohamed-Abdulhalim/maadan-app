<div align="center">

<img src="docs/icon.png" width="120" alt="Maadan app icon, a drop of liquid copper pulling in a smaller one" />

# Maadan

**What to do, what not to do, and words you can send.**

An offline Android app about people: work, friends, pressure, and the popular psychology that turned out to be wrong.

[![Build APK](https://github.com/Mohamed-Abdulhalim/maadan-app/actions/workflows/android.yml/badge.svg)](https://github.com/Mohamed-Abdulhalim/maadan-app/actions/workflows/android.yml)

[**Download the APK**](https://github.com/Mohamed-Abdulhalim/maadan-app/releases/latest/download/maadan.apk)

<img src="docs/screens.png" width="900" alt="Five Maadan screens: a work card in copper, a self-defence card in iron, the advice sheet, a fool's gold card and the list of situations" />

</div>

---

## Why I built this

In Egypt we say that hard times show people's معادن, the metals they're made of. That's where the name comes from.

I wanted something to open instead of a feed, and something I could check at the exact moment I needed it. Most advice about people is either too vague to use ("communicate clearly") or quotes a study that later fell apart. So every card here starts from a real situation and ends with something you can actually do.

## What's on a card

| | |
|---|---|
| **The situation** | "Your manager presents your work as their own" |
| **Do this, not this** | One move, and the mistake that feels right |
| **Words you can send** | Ready to copy |
| **When this advice is wrong** | Because it sometimes is |
| **How solid it is** | Research, mixed evidence, experience, or popular but shaky |

It's about spotting manipulation and handling it, not using it on people.

## The metals

Each kind of card is a metal, and how two pieces of it behave shows the relationship.

| Kind | Metal |
|---|---|
| **At work** | Copper on its own green patina |
| **In life** | Gold |
| **Self-defence** | Iron on rust. It grows spikes |
| **Your call** | Mercury on cinnabar red, its own ore. Two drops that merge once you answer |
| **Fool's gold** | Pyrite, for famous ideas that didn't hold up |

It isn't a video or a set of pictures. One GPU shader draws the metal live, so it melts from one card into the next as you scroll, and the reflections move when you tilt the phone. If your phone is too slow for it, the app lowers its own detail until it isn't.

## How it works

- **What's happening?** opens a list of situations and takes you straight to the advice.
- **A deck that ends.** 5 cards a day (or 10, or 15), then it's done until tomorrow.
- **It asks you back.** Saved cards return as questions after 3 days, then 7, 21 and 60.
- **It's offline.** No account, no tracking, no notifications.
- **It updates when I say so.** One button checks this repo for new cards. A broken pack is refused and the old one stays.

## Install it

1. On your Android phone, open [maadan.apk](https://github.com/Mohamed-Abdulhalim/maadan-app/releases/latest/download/maadan.apk)
2. If Android asks, allow your browser to install unknown apps
3. Tap **Install**

New versions install over the old one and keep your progress. It needs Android 8 or newer.

## Adding cards

All the content is in [`content/cards.json`](content/cards.json). Add cards at the end, raise `version` by one, and merge. The app picks them up from **Vault, Update cards**, with no reinstall.

## Built with

| | |
|---|---|
| **App** | Kotlin and Jetpack Compose |
| **Metal** | One OpenGL ES fragment shader, in [`metal.frag`](app/src/main/res/raw/metal.frag) |
| **Type** | Unbounded and Figtree, both under the [Open Font License](licenses) |
| **Tests** | JUnit and Robolectric, including a run through a whole day of the app |
| **Builds** | GitHub Actions tests every pull request and publishes the APK from `main` |

It shares its deck and scheduling with [Khazna](https://github.com/Mohamed-Abdulhalim/khazna-app), my money app.

## Run it yourself

```bash
git clone https://github.com/Mohamed-Abdulhalim/maadan-app.git
cd maadan-app
./gradlew assembleDebug
```

You need Java 17 or newer and the Android SDK. The key in `signing/` is public on purpose, so every build can install over the last one. Use your own if you publish a fork.

---

<div align="center">

Made in Cairo by **Mohamed Abdelhalim** · [halim.pro](https://halim.pro)

<sub>MIT licensed. The research belongs to the people credited on each card.</sub>

</div>
