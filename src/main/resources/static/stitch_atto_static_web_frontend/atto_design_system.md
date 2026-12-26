---
name: "ATTO — Transit & Wallet Design System"
description: "Crisp Transit Azure light-first design system for ATTO public transport wallet, cards, and admin prototype."
---

## Overview

ATTO is Uzbekistan's public transport payment and digital transit card platform. The interface communicates civic trust, everyday speed, and clarity for passengers on the go as well as operators inspecting the system. The visual style pairs **Corporate / Modern** clarity with **Pill & Soft** tactile layering: clean `#F8F9FF` daylight surfaces, deep transit azure (`#0047A9` / `#0B5ED7`) for primary actions, sky cyan (`#00658D` / `#3DBEFF`) for transit accents, and crisp `0px` shadow tonal elevation.

## Colors

The palette anchors on **Crisp Transit Azure** with tonal surface containers to separate cards and panels without heavy drop shadows. Semantic status tokens (`success`, `warning`, `error`) are reserved strictly for state feedback, validation, and explicit "API ulanmagan / TEST" badges—never used decoratively.

- **Primary:** Deep Transit Blue (`#0047A9`) for primary CTAs, active tabs, and brand identity.
- **Secondary:** Sky Cyan (`#00658D` / `#3DBEFF`) for transit route badges, card highlights, and secondary actions.
- **Surface Hierarchy:** Daylight `#F8F9FF` base with `#FFFFFF` (`surface-container-lowest`) cards and `#EFF4FF` / `#E5EEFF` recessed containers.

```yaml
colors:
  success: "#15803D"
  on-success: "#FFFFFF"
  success-container: "#DCFCE7"
  on-success-container: "#14532D"
  warning: "#B45309"
  on-warning: "#FFFFFF"
  warning-container: "#FEF3C7"
  on-warning-container: "#78350F"
  light:
    primary: "#0047A9"
    on-primary: "#FFFFFF"
    primary-container: "#0B5ED7"
    on-primary-container: "#DAE2FF"
    secondary: "#00658D"
    on-secondary: "#FFFFFF"
    secondary-container: "#3DBEFF"
    on-secondary-container: "#004A69"
    tertiary: "#883100"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#B04100"
    on-tertiary-container: "#FFDCCF"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#F8F9FF"
    on-background: "#0B1C30"
    surface: "#F8F9FF"
    surface-dim: "#CBDBF5"
    surface-bright: "#F8F9FF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#EFF4FF"
    surface-container: "#E5EEFF"
    surface-container-high: "#DCE9FF"
    surface-container-highest: "#D3E4FE"
    on-surface: "#0B1C30"
    surface-variant: "#DEE2F3"
    on-surface-variant: "#424654"
    outline: "#737785"
    outline-variant: "#C2C6D6"
    inverse-surface: "#213145"
    inverse-on-surface: "#EAF1FF"
    inverse-primary: "#B0C6FF"
  dark:
    primary: "#B0C6FF"
    on-primary: "#002C6F"
    primary-container: "#0B5ED7"
    on-primary-container: "#DAE2FF"
    secondary: "#83CFFF"
    on-secondary: "#00344B"
    secondary-container: "#03A8E8"
    on-secondary-container: "#003952"
    tertiary: "#FFB597"
    on-tertiary: "#591D00"
    tertiary-container: "#B04100"
    on-tertiary-container: "#FFDCCF"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#031427"
    on-background: "#D3E4FE"
    surface: "#031427"
    surface-dim: "#031427"
    surface-bright: "#2A3A4F"
    surface-container-lowest: "#000F21"
    surface-container-low: "#0B1C30"
    surface-container: "#102034"
    surface-container-high: "#1B2B3F"
    surface-container-highest: "#26364A"
    on-surface: "#D3E4FE"
    surface-variant: "#424654"
    on-surface-variant: "#C2C6D6"
    outline: "#8C909F"
    outline-variant: "#424654"
    inverse-surface: "#D3E4FE"
    inverse-on-surface: "#213145"
    inverse-primary: "#0057CC"
```

## Typography

**Space Grotesk** provides geometric, technical authority for headings and metrics, **Manrope** ensures crisp legibility for Uzbek Latin body copy and form labels, and **JetBrains Mono** renders masked phone numbers, card UIDs, and API endpoint status tags with `tabular-nums`.

```yaml
typography:
  display-lg:
    fontFamily: "Space Grotesk"
    fontSize: 40px
    fontWeight: 700
    lineHeight: 46px
    letterSpacing: -0.75px
  display-lg-mobile:
    fontFamily: "Space Grotesk"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.5px
  headline-lg:
    fontFamily: "Space Grotesk"
    fontSize: 32px
    fontWeight: 700
    lineHeight: 38px
    letterSpacing: -0.4px
  headline-lg-mobile:
    fontFamily: "Space Grotesk"
    fontSize: 24px
    fontWeight: 700
    lineHeight: 30px
    letterSpacing: -0.25px
  headline-md:
    fontFamily: "Space Grotesk"
    fontSize: 22px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: -0.2px
  title-md:
    fontFamily: "Space Grotesk"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Manrope"
    fontSize: 16px
    fontWeight: 500
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Manrope"
    fontSize: 14px
    fontWeight: 500
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Manrope"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-sm:
    fontFamily: "Manrope"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0.2px
  mono-sm:
    fontFamily: "JetBrains Mono"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 18px
    letterSpacing: 0px
```

## Layout & Spacing

A single-column stacked card flow on auth (`max-w-md` centered) and a responsive container (`max-w-5xl` on passenger and admin views) built on a strict `4px`/`8px` spacing scale. Mobile viewports (`390px`) stack all sections vertically with `16px` page padding; desktop viewports (`1280px`) expand into balanced 2-column grids where appropriate while keeping navigation clean and tabbed.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 16px
  gutter-lg: 24px
  gutter-xl: 32px
  section: 40px
  page-margin: 24px
```

## Elevation & Depth

Tonal surface layering (`surface` → `surface-container-low` → `surface-container-lowest`) combined with crisp `1px` `outline-variant` hairline borders. Zero heavy drop shadows, zero glassmorphism or `backdrop-blur`.

## Shapes

**Pill & Soft** geometry: `20px` (`lg`) outer card corners, `12px` (`md`) form inputs and inner panels, and `9999px` (`full`) pill buttons and status chips.

```yaml
rounded:
  sm: 8px
  DEFAULT: 12px
  md: 12px
  lg: 20px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Fast, utilitarian transitions for button presses and tab switches (`120ms ease-out`), with slightly slower panel reveals (`220ms cubic-bezier(0.2, 0, 0, 1)`). Respect `prefers-reduced-motion` and animate only `transform`, `opacity`, and `color`.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 220ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Language:** Uzbek (Latin script), concise, clear, and polite.
- **Tone:** Reliable, transparent, non-technical for passengers; explicitly honest about unimplemented endpoints (`Hozircha backendga ulanmagan`, `TEST / SIMULYATSIYA` when ready).
- **Actions:** Verb-driven labels (`Kirish`, `Ro‘yxatdan o‘tish`, `Chiqish`, `Profilni yangilash`). Never `OK` or `Submit`.
- **Errors & Empty States:** Always show user-friendly non-secret error messages for `400`, `401`, `403`, `409`, `500`, and network unavailability, plus clear empty states for disconnected MVP modules.

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Badge** → `@components/badge.html` — `badge-numeric`, `badge-dot`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **Tabs** → `@components/tabs.html` — `tabs-horizontal`, `tabs-with-icon`
