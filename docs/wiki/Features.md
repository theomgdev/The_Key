# Features

> The Key 2.0 is under active development. This page describes the 2.0 feature set; the [Changelog](https://github.com/theomgdev/The_Key/blob/master/CHANGELOG.md) lists what has shipped in each release.

The app follows one design rule: **calm for newcomers, deep for planners**. Everything below the basics is one tap away and never in the way.

*Settings → Detail level* decides how much the editor shows at first: **Simple** (title, day, Key), **Standard** (also time, life area, and a goal's measure and deadline) or **Expert** (everything, plus the energy filter on Plan). Whatever is hidden stays one tap away under *More*.

## Today

| Feature | Details |
|---|---|
| **The Key task** | The one task that would make today a success. Shown at the top with a subtle brass glow. |
| Focus list | A short list (five by default; 3, 5, 7 or 10 in Settings) of what you plan to do today. |
| Due & overdue | Shown calmly. Overdue items offer *reschedule*, *shrink* or *let go*, never a red wall. |
| Key turn | A brief celebration when you complete a task. Can be turned off. |
| Done today | A quiet list of what you finished, for the end-of-day feeling of progress. |

## Tasks

| Feature | Details |
|---|---|
| Quick add | Natural language in English and Turkish: dates, times, `#area`, `!priority`, `~duration`. See [Getting Started](Getting-Started#4-quick-add-syntax). |
| Steps & sub-tasks | Break anything down; progress rolls up to the parent. |
| Implementation intention | Optional "When … I will …" line on any task or habit. |
| Estimates | `~30m`; the focus timer can record the actual time so you learn your own estimating bias. |
| Reminders | Per task; plus an evening "plan tomorrow tonight" nudge. |
| Fading tasks *(opt-in)* | Tasks you ignore slowly fade and then move to a **graveyard** you can review and restore. Off by default; thresholds adjustable. |

## Goals

| Feature | Details |
|---|---|
| Horizons | 1, 3, 5 and 10 years. |
| Life areas | Nine areas: health, money, home & things, skills, people, growth, work, giving and joy. |
| Why | The reasons behind the goal. Shown next to related tasks. |
| Who I become | The person you grow into by pursuing it. |
| S.M.A.R.T. | Specific, Measurable, Achievable, Relevant, Time-bound fields. |
| Measurable progress | A number with a target (e.g. 3 / 12 books). |
| WOOP | Wish, Outcome, Obstacle, Plan, shown together on the goal page. |

## Habits

Habits repeat every day, on weekdays, every few days, weekly, monthly or yearly, with **forgiving streaks**: one missed day pauses the streak instead of zeroing it ("never miss twice"). Every seven in a row earns the grace day back.

## Views

| View | What it shows |
|---|---|
| Smart | A transparent score combining importance, goal link, due date, effort and age. Each task shows *why* it ranks where it does. |
| By day | What is planned for each coming day. |
| Eisenhower matrix | Urgent × important quadrants. |
| By goal | Tasks grouped under the goal they serve. |
| By area | Tasks grouped by life area. |
| Sort | 14 built-in orders: importance, due date, quickest or longest first, easiest or hardest first, most progress, farthest or nearest horizon, newest, oldest, life area, or the order you added them. |
| AI sort *(optional)* | Sort by any criterion in plain words. |

## Compass

Three personal lists carried over from the original app: **Turn-ons** (what lights you up), **Turn-offs** (what drains you) and **Rules to myself**. Useful in the weekly review and when deciding what to say no to.

## Review

A weekly guided review: wins first, then what is stuck, then the plan for next week. Fresh-start prompts appear at natural new beginnings: Mondays and the first of the month.

## Rewards

Quiet rewards for real progress: **points** (tasks, Key tasks, habit check-ins, goal progress, planning tomorrow tonight, weekly reviews, focus time, a goal's *why*), **doors** (levels with titles) and **40 achievements**. In the evening a *Today's harvest* card shows the day's wins and leads into planning tomorrow. Nothing is earned for opening the app, nothing decays, and undo takes back only what it undid. The trophy room (the trophy icon at the top) lists every achievement and exactly how points are earned. Settings → *Points & achievements* and *Sounds* turn them off.

## Focus timer

A simple timebox for the current task. Pause, resume, extend. It never punishes running over.

## Widget

A home-screen widget with today's Key task and focus list.

## Optional AI

Off by default. With your own key (or a local model) the assistant can:

- make a task or goal S.M.A.R.T.;
- break it into steps and estimate durations;
- prioritise or sort by **any** criterion you describe ("most prestige first", "highest return", "easiest first");
- put tasks into life areas (applied at once, with Undo);
- add, edit, complete or delete tasks through chat (every change is shown for approval first);
- help you review your week in the chat;
- answer "what should I do now?".

See [AI Setup](AI-Setup).

## Data

Local JSON storage with atomic writes and rotating backups. Export and import through the system file picker. No account, no cloud, no analytics.

## Appearance and languages

Themes: Midnight Brass (dark), Parchment (light), AMOLED black, Material You accent on Android 12+. Languages: English and Turkish ([help translate](Translating)).
