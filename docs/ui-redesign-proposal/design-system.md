# AlumniBridge Design System Specification (v2.0)

## 1. Design Philosophy & Brand Identity

AlumniBridge is the digital heartbeat of the collegiate community. Its visual design must embody:
1. **Academic Authority & Institutional Trust**: Rooted in deep collegiate blues (`#0F172A`, `#1E293B`) inspired by premier world-class universities and enterprise software.
2. **Professional Career Readiness**: Clean, structured, LinkedIn-caliber networking and job hunting paradigms with high-density information architecture.
3. **Clarity, Contrast & Accessibility (WCAG 2.1 AA Compliant)**: Elimination of low-contrast text, excessive emojis, and harsh pure-black surfaces.
4. **Delight through Subtle Detail**: 1px micro-borders (`#E2E8F0`), muted semantic badge tints, and fluid transitions without distracting animations.

---

## 2. Color System & Design Tokens

### A. Primary Brand Palette
```css
:root {
  /* Brand Navy (Authoritative, Primary) */
  --color-brand-950: #020617;
  --color-brand-900: #0F172A; /* Primary Brand & Header Background */
  --color-brand-800: #1E293B; /* Card Headers & Secondary Surfaces */
  --color-brand-700: #334155;
  --color-brand-600: #475569;

  /* Accent Blue (Interactive, CTAs, Links) */
  --color-primary-600: #2563EB; /* Primary Button & Action Color */
  --color-primary-500: #3B82F6; /* Hover Action State */
  --color-primary-400: #60A5FA;
  --color-primary-100: #DBEAFE;
  --color-primary-50:  #EFF6FF; /* Active Pill & Selection Background */

  /* Secondary Sky (Collegiate Highlights) */
  --color-sky-500: #0EA5E9;
  --color-sky-400: #38BDF8;
  --color-sky-100: #E0F2FE;
}
```

### B. Neutral & Surface Palette
```css
:root {
  /* Canvas Backgrounds */
  --bg-page:         #F8FAFC; /* Slate 50: Clean, bright canvas */
  --bg-surface:      #FFFFFF; /* White: Primary card and table background */
  --bg-surface-subtle: #F1F5F9; /* Slate 100: Input fills and table headers */
  --bg-surface-elevated: #FFFFFF; /* Dropdowns, popovers, modals */

  /* Borders & Dividers */
  --border-subtle:   #E2E8F0; /* Slate 200: Default 1px card and divider border */
  --border-muted:    #CBD5E1; /* Slate 300: Form field borders */
  --border-strong:   #94A3B8; /* Slate 400: Focus/hover boundaries */

  /* Text & Content Hierarchy */
  --text-primary:    #0F172A; /* Slate 900: Headings, high-emphasis text (Contrast: 16:1) */
  --text-secondary:  #475569; /* Slate 600: Body copy, labels, table cells */
  --text-muted:      #64748B; /* Slate 500: Timestamps, captions, metadata */
  --text-inverse:    #FFFFFF; /* White: Text on navy headers/buttons */
}
```

### C. Semantic Status Palette (Subtle Tinting)
Status badges use a **triple-token formula**: Light tinted background + dark saturated text + subtle boundary border.
```css
:root {
  /* Success (Accepted, Verified, Online) */
  --status-success-bg:     #ECFDF5;
  --status-success-text:   #047857;
  --status-success-border: #A7F3D0;

  /* Pending / Warning (Under Review, Expiring, Mentor Match) */
  --status-warning-bg:     #FFFBEB;
  --status-warning-text:   #B45309;
  --status-warning-border: #FDE68A;

  /* Info / Shortlisted (Shortlisted, RSVP'd, Student) */
  --status-info-bg:        #EFF6FF;
  --status-info-text:      #1D4ED8;
  --status-info-border:    #BFDBFE;

  /* Danger / Rejected (Rejected, Blocked, Cancelled) */
  --status-danger-bg:      #FEF2F2;
  --status-danger-text:    #B91C1C;
  --status-danger-border:  #FECACA;

  /* Neutral / Draft (Archived, Inactive) */
  --status-neutral-bg:     #F1F5F9;
  --status-neutral-text:   #475569;
  --status-neutral-border: #CBD5E1;
}
```

---

## 3. Typography Scale & System

* **Primary Font Family**: `Inter`, `-apple-system`, `BlinkMacSystemFont`, `"Segoe UI"`, `Roboto`, `sans-serif`
* **Display / Brand Font Family**: `Plus Jakarta Sans`, `Inter`, `sans-serif`

| Token | Size | Line Height | Weight | Typical Usage |
| :--- | :--- | :--- | :--- | :--- |
| `--font-xs` | 0.75rem (12px) | 1rem (16px) | 500 / 600 | Badges, timestamps, fine print |
| `--font-sm` | 0.875rem (14px) | 1.25rem (20px) | 400 / 500 | Table cells, secondary body, form inputs |
| `--font-base` | 1.000rem (16px) | 1.50rem (24px) | 400 / 500 | Primary body text, card copy |
| `--font-lg` | 1.125rem (18px) | 1.75rem (28px) | 600 | Card titles, modal headers |
| `--font-xl` | 1.250rem (20px) | 1.75rem (28px) | 600 / 700 | Section titles, widget headers |
| `--font-2xl` | 1.500rem (24px) | 2.00rem (32px) | 700 | Page titles, KPI card numbers |
| `--font-3xl` | 1.875rem (30px) | 2.25rem (36px) | 700 / 800 | Top-level dashboard headers |
| `--font-4xl` | 2.250rem (36px) | 2.50rem (40px) | 800 | Landing page hero titles |

---

## 4. Spacing, Radii & Elevation Rules

### A. Spacing Scale (4px Base Grid)
`--space-1: 4px` | `--space-2: 8px` | `--space-3: 12px` | `--space-4: 16px` | `--space-6: 24px` | `--space-8: 32px` | `--space-12: 48px` | `--space-16: 64px`

### B. Border Radius Rules
* **Inputs, Buttons, Dropdown Menus**: `6px` (`rounded-md`) — crisp, modern precision.
* **Content Cards, Tables, KPI Blocks**: `10px` (`rounded-lg`) — friendly but professional.
* **Modals & Elevated Drawers**: `12px` (`rounded-xl`).
* **Avatars, Status Pills, Badges**: `9999px` (`rounded-full`).

### C. Elevation & Shadow Tokens
* `--shadow-xs`: `0 1px 2px 0 rgba(0, 0, 0, 0.05)` (Cards at rest)
* `--shadow-sm`: `0 1px 3px 0 rgba(0, 0, 0, 0.08), 0 1px 2px -1px rgba(0, 0, 0, 0.08)` (Active cards, buttons)
* `--shadow-md`: `0 4px 6px -1px rgba(0, 0, 0, 0.08), 0 2px 4px -2px rgba(0, 0, 0, 0.06)` (Hover states, dropdowns)
* `--shadow-lg`: `0 10px 15px -3px rgba(0, 0, 0, 0.08), 0 4px 6px -4px rgba(0, 0, 0, 0.04)` (Modals, fixed drawers)

---

## 5. UI Component Specifications

### A. Button Hierarchy
1. **Primary Button** (`.btn-primary`):
   - Background: `var(--color-primary-600)` (`#2563EB`)
   - Text: `#FFFFFF`, Font-weight: `600`, Font-size: `14px`
   - Padding: `8px 16px`, Border-radius: `6px`, Border: none
   - Hover: `background: #1D4ED8`, transform: `translateY(-1px)`
2. **Secondary Button** (`.btn-secondary`):
   - Background: `var(--bg-surface)`, Border: `1px solid var(--border-subtle)`
   - Text: `var(--text-primary)`, Hover: `background: var(--bg-surface-subtle)`
3. **Ghost / Subtle Button** (`.btn-ghost`):
   - Background: `transparent`, Text: `var(--text-secondary)`, Hover: `background: #F1F5F9; color: var(--color-primary-600)`
4. **Destructive Button** (`.btn-danger`):
   - Background: `#FEF2F2`, Border: `1px solid #FECACA`, Text: `#DC2626`
   - Hover: `background: #DC2626; color: #FFFFFF`

### B. Form Inputs
- Height: `40px`
- Border: `1px solid var(--border-muted)` (`#CBD5E1`)
- Background: `var(--bg-surface)` (`#FFFFFF`)
- Focus State: Border color `var(--color-primary-600)` with `box-shadow: 0 0 0 3px rgba(37, 99, 235, 0.15)`
- Error State: Border color `#EF4444` with `box-shadow: 0 0 0 3px rgba(239, 68, 68, 0.15)`

### C. Data Table Standard (Admin & Job Applicants)
- **Container**: Bordered card with `1px solid var(--border-subtle)` and `border-radius: 10px`, overflow hidden.
- **Header**: Background `var(--bg-page)` (`#F8FAFC`), border-bottom `1px solid var(--border-subtle)`.
  - Column Labels: Uppercase, font-size `12px`, letter-spacing `0.05em`, color `var(--text-muted)`.
- **Row Styling**: Height `56px`, hover background `#F8FAFC`, transition `background 0.15s ease`.
- **Zebra Striping**: Discontinued in favor of clean 1px bottom border dividers (`#F1F5F9`).

### D. KPI Summary Cards (Admin & Alumni Dashboards)
- Layout: 4-column responsive grid (`grid-cols-1 md:grid-cols-2 lg:grid-cols-4`).
- Card Anatomy:
  - Top Row: Metric Label (13px, `var(--text-muted)`) + Icon Container (36x36px with tinted background).
  - Metric Value: 28px bold font, `var(--text-primary)`.
  - Trend Indicator / Subtext: e.g. `+12% vs last month` in green or `Requires immediate review` in amber.

### E. Empty State Pattern
- Replaces raw text `"No applications submitted yet."` with:
  1. Illustrated SVG icon (48x48px, slate neutral tinted circle).
  2. Headline (16px, semi-bold `var(--text-primary)`): e.g. *"No applications submitted yet"*.
  3. Contextual Body Copy (14px, `var(--text-muted)`): *"When students apply to posted jobs, their application records and resumes will appear here for review."*
  4. Primary Action Button: e.g. `[ View Active Job Postings ]` or `[ Post a New Opportunity ]`.

### F. Global Navigation Header
- Height: `64px` fixed/sticky with `z-index: 1000`.
- Background: `rgba(15, 23, 42, 0.95)` (Deep Navy) with `backdrop-filter: blur(8px)` and `border-bottom: 1px solid rgba(255, 255, 255, 0.1)`.
- Brand Logo: Custom geometric collegiate bridge crest icon in electric sky blue (`#38BDF8`) + clean bold typography `"AlumniBridge"`.
- Navigation Links: Clean SVG icons + title, active pill indicator (`bg-white/10`).
- User Menu: Avatar circle with role badge pill + dropdown menu.

### G. High-Contrast Accessible Footer
- Background: `#0F172A` (Slate 900)
- Text Color: `#94A3B8` (Slate 400), Headings: `#FFFFFF` (100% white)
- Contrast Ratio: Exceeds 7:1 (AAA compliance)
- Structure:
  - Column 1: Institutional identity, mission, accredited alumni cell details.
  - Column 2: Quick navigation links.
  - Column 3: College support centers & verification contact.
  - Column 4: Direct contact & developer attribution dock.

---

## 6. Iconography System
- Standard: **Feather / Lucide SVG Icon Set** (or Bootstrap Icons SVG).
- Rules:
  - Size: Exactly 18px x 18px for buttons and navigation; 20px x 20px for card headers.
  - Stroke Width: Uniform 1.75px.
  - Emojis strictly eliminated from data tables, navigation, and administrative controls.
