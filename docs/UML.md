# UML

Diagrams of The Key 2.0 as built. They are the reference the QA passes test against (see [qa/](qa/)).
GitHub renders the Mermaid blocks. The code is the source of truth when they differ.

## Use cases

```mermaid
flowchart LR
  user((Person))
  ai((AI provider<br/>optional, own key))
  os((Android))
  subgraph app[The Key]
    UC1[Onboard: first goal, why, reminder]
    UC2[Quick-add a task / habit / note<br/>!1-3 · ~15m · #area · dates]
    UC3[Pick today's Key]
    UC4[Complete / undo / postpone / delete]
    UC5[Set a goal by horizon<br/>1·3·5·10 years, why, who, WOOP]
    UC6[Break a goal into steps, log progress]
    UC7[Plan: smart, by day, matrix, by goal, by area]
    UC8[Focus session with timer and breaks]
    UC9[Compass lists: turn-ons, turn-offs, rules]
    UC10[Daily and weekly review]
    UC11[Export / import / restore a backup]
    UC12[Import 1.x data]
    UC13[Ask AI: chat, sort, break down, SMART<br/>every change is a proposal to approve]
    UC14[Settings: theme, language, fading, reminders]
    UC15[Widget: Key and today's list]
  end
  user --- UC1 & UC2 & UC3 & UC4 & UC5 & UC6 & UC7 & UC8 & UC9 & UC10 & UC11 & UC12 & UC13 & UC14 & UC15
  UC13 --- ai
  os -. reminders, boot, time change .- UC14
  os -. updates .- UC15
```

## Core model

```mermaid
classDiagram
  class Item {
    long id, parent
    int kind  (TASK, GOAL, HABIT, NOTE)
    int status (OPEN, DONE, DROPPED, FADED)
    String title, notes, why, who, ifThen, obstacle, area, list
    int horizon (none…10 years, someday)
    long due, remind; boolean dueTime
    int minutes, energy, importance, effort
    double target, current; String unit
    String repeat; int streak, best, misses; long lastDone
    long created, updated, completed, touched
    boolean key
  }
  class Store {
    List~Item~ items
    JSONArray lists
    JSONObject meta
    load() / save() atomic, 7 daily backups
    toJson() / fromJson() / check()
    complete() / remove() / restore()
    applyFading() / tidyKeys() / importLegacy()
  }
  class QuickParse
  class Repeat
  class Score
  class Dates
  class AiClient
  class AiFeatures
  Store "1" o-- "*" Item
  Item "0..1" <-- "*" Item : parent (goal → steps)
  QuickParse ..> Item : builds
  Repeat ..> Item : next due
  Score ..> Item : smart order, streaks
  AiFeatures ..> Store : proposal (add/edit/complete/delete/reorder)
  AiFeatures ..> AiClient : OpenAI-compatible · Anthropic · Gemini
```

## Item lifecycle

```mermaid
stateDiagram-v2
  [*] --> OPEN : add (quick-add, editor, AI proposal, share, import)
  OPEN --> DONE : complete
  DONE --> OPEN : undo / reopen
  OPEN --> DROPPED : drop (goal)
  DROPPED --> OPEN : reopen
  OPEN --> FADED : fading on and untouched for N days
  FADED --> OPEN : restore from Plan → faded
  FADED --> [*] : vanish (opt-in, confirmed)
  OPEN --> [*] : delete (undo restores)
  note right of OPEN
    Habits stay OPEN: completing one sets lastDone and the streak
    ("never miss twice": one grace day, a clean week earns it back).
    A repeating task moves its due date instead of closing.
  end note
```

## Focus session

```mermaid
stateDiagram-v2
  [*] --> Running : start (length chip)
  Running --> Paused : pause
  Paused --> Running : resume
  Running --> Running : +5 min
  Running --> Break : time is up (minutes logged once)
  Break --> Running : next round
  Break --> [*] : skip break / finish
  Running --> [*] : stop (asks first)
  note right of Running
    Kept in prefs: survives rotation, screen off,
    clock changes (elapsedRealtime) and process death.
  end note
```

## Activity shell and lifecycle

```mermaid
sequenceDiagram
  participant OS as Android
  participant A as MainActivity
  participant S as Store
  participant P as Screen (tab or pushed page)
  OS->>A: onCreate(saved?)
  A->>S: load (backup fallback, recovered flag)
  A->>A: 1.x import once, fading, tidy Keys
  A->>P: showTab(saved tab) · push Settings if it was open
  Note over A: fresh start only: handle share / notification intent
  P->>S: change
  S-->>A: onStoreChanged → refresh page, save after 400 ms, widget, alarms
  OS->>A: configuration change (rotation, size) → re-render, keep scroll
  OS->>A: dark mode / font / density / language → recreate after open sheets close
  OS->>A: onPause → save · process may die · state: tab, Settings, focus session
```
