# FlowPay Design Specification

## Overview
FlowPay is a full-stack sandbox payment simulator built for educational and portfolio purposes. This document defines the visual design language, UI/UX patterns, screen layouts, and mandatory sandbox branding across all surfaces.

---

## 1. Design System

### 1.1 Color Palette

#### Primary Colors
- **Primary Blue:** `#2563EB` — Main action buttons, app bar, active states
- **Primary Dark Blue:** `#1E40AF` — Button pressed state, hover effects
- **Success Green:** `#10B981` — Successful transactions, confirmations
- **Warning Orange:** `#F59E0B` — Pending states, cautionary actions
- **Error Red:** `#EF4444` — Failed transactions, error states

#### Neutral Colors
- **Background White:** `#FFFFFF` — Main backgrounds
- **Surface Gray:** `#F3F4F6` — Card backgrounds, secondary surfaces
- **Border Gray:** `#E5E7EB` — Dividers, borders
- **Text Dark:** `#1F2937` — Primary text
- **Text Light:** `#6B7280` — Secondary text, helper text
- **Text Muted:** `#9CA3AF` — Disabled states, placeholders

#### Sandbox Branding Colors
- **Sandbox Badge Bg:** `#FEF3C7` (soft amber)
- **Sandbox Badge Text:** `#92400E` (dark amber/brown)
- **Demo Label Bg:** `#FFE4E6` (light pink)
- **Demo Label Text:** `#BE185D` (dark pink)

### 1.2 Typography

#### Font Family
- Primary: `Roboto` (system fallback: `-apple-system, BlinkMacSystemFont, sans-serif`)
- Monospace: `Roboto Mono` (for transaction IDs, amounts)

#### Font Sizes & Weights
- **Display Large:** 32sp, Weight 700 (screen titles, large headers)
- **Headline 1:** 28sp, Weight 600 (section headers, prominent text)
- **Title 1:** 22sp, Weight 600 (subsection headers)
- **Title 2:** 18sp, Weight 600 (card titles, dialog headers)
- **Body Large:** 16sp, Weight 400 (body text, descriptions)
- **Body Medium:** 14sp, Weight 400 (secondary body text)
- **Body Small:** 12sp, Weight 400 (helper text, metadata)
- **Label Large:** 14sp, Weight 600 (button labels, badges)
- **Label Medium:** 12sp, Weight 600 (chips, small labels)
- **Caption:** 11sp, Weight 400 (timestamps, footnotes)

### 1.3 Spacing & Layout

#### Standard Spacing Scale (dp)
```
4dp, 8dp, 12dp, 16dp, 24dp, 32dp, 48dp, 64dp
```

#### Padding Standards
- Screens: 16dp horizontal, 8dp vertical (top/bottom)
- Cards: 16dp
- Bottom Sheets: 20dp horizontal, 24dp top, 32dp bottom (with safe area)
- Buttons: 12dp vertical, 16dp horizontal

#### Corner Radius
- Buttons: 8dp
- Cards: 12dp
- Dialogs/Bottom Sheets: 20dp (top corners)
- Input Fields: 8dp

#### Elevation (Material 3)
- Buttons: 4dp
- Cards: 2dp
- App Bar: 4dp
- Floating Action Button: 6dp
- Dialogs: 10dp

---

## 2. Component Library

### 2.1 Buttons

#### Primary Button
- Background: Primary Blue (`#2563EB`)
- Text: White, Label Large (600 weight)
- Padding: 12dp vertical, 24dp horizontal
- Corner Radius: 8dp
- Elevation: 4dp
- Pressed State: Primary Dark Blue (`#1E40AF`)
- Disabled State: Border Gray (`#E5E7EB`), Text Light (`#6B7280`)
- Min Height: 48dp

#### Secondary Button
- Background: Surface Gray (`#F3F4F6`)
- Text: Text Dark (`#1F2937`), Label Large
- Border: 1dp, Border Gray (`#E5E7EB`)
- Padding: 12dp vertical, 24dp horizontal
- Corner Radius: 8dp
- Pressed State: Border Gray, background darker
- Min Height: 48dp

#### Icon Button
- Size: 48dp × 48dp
- Ripple: 24dp radius
- Icon Size: 24dp
- Color: Primary Blue (`#2563EB`)

### 2.2 Input Fields

#### Text Input
- Background: Surface Gray (`#F3F4F6`)
- Border: 1dp, Border Gray (`#E5E7EB`)
- Corner Radius: 8dp
- Padding: 12dp horizontal, 16dp vertical
- Text: Body Medium, Text Dark
- Placeholder: Body Medium, Text Muted
- Focus State: Border Primary Blue, slight shadow
- Error State: Border Error Red, error text in Error Red
- Min Height: 48dp

#### PIN Input (4-digit circles)
- Circle Diameter: 48dp
- Spacing Between Circles: 12dp
- Background Filled: Primary Blue (`#2563EB`)
- Background Empty: Surface Gray (`#F3F4F6`)
- Text: Monospace, 24sp, White (filled), Text Muted (empty)
- Cursor: Primary Blue, 2dp width

### 2.3 Cards

#### Transaction Card
- Background: White
- Border: 1dp, Border Gray
- Corner Radius: 12dp
- Padding: 16dp
- Shadow: 2dp elevation
- Contents: Amount (Title 2), Recipient/Sender (Body Medium), Timestamp (Caption)
- Status Badge: 24dp × 24dp, right side

#### Balance Card
- Background: Primary Blue (`#2563EB`) gradient to Primary Dark Blue (`#1E40AF`)
- Text: White
- Corner Radius: 12dp
- Padding: 24dp
- Contents: "Available Balance" (Body Medium), Amount (Display Large), "₹" in monospace
- Shadow: 4dp elevation

### 2.4 Badges & Labels

#### Sandbox Mode Badge
- Background: Sandbox Badge Bg (`#FEF3C7`)
- Text: Sandbox Badge Text (`#92400E`), Label Medium (600 weight)
- Padding: 4dp horizontal, 2dp vertical
- Corner Radius: 4dp
- Border: 1dp, `#F59E0B`
- Icon: Info icon (16dp), left of text
- Usage: **Persistent on all screens in top-right or top-center area**

#### Demo Transaction Label
- Background: Demo Label Bg (`#FFE4E6`)
- Text: Demo Label Text (`#BE185D`), Label Medium (600 weight)
- Padding: 6dp horizontal, 3dp vertical
- Corner Radius: 4dp
- Usage: **On all receipts, success screens, and notification previews**

#### Status Badges
- **Success:** Background Success Green, text White, Label Medium
- **Pending:** Background Warning Orange, text White, Label Medium
- **Failed:** Background Error Red, text White, Label Medium

### 2.5 Bottom Sheet

- Background: White
- Corner Radius: 20dp (top corners only)
- Padding: 20dp horizontal, 24dp top, 32dp bottom
- Handle Bar: 4dp × 40dp, Border Gray, centered top
- Elevation: 10dp
- Scrim: Transparent Black, 32% opacity

### 2.6 Dialogs

#### Confirmation Dialog
- Background: White
- Corner Radius: 12dp
- Padding: 24dp
- Title: Headline 1
- Content: Body Medium
- Buttons: Primary Button (confirm) + Secondary Button (cancel), stacked or horizontal
- Icon: 48dp × 48dp, centered above title

---

## 3. Screen Layouts & Specifications

### 3.1 Splash / Loading Screen

**Layout:**
- Full screen, centered
- FlowPay logo: 80dp × 80dp, Primary Blue gradient
- App name "FlowPay" below logo: Display Large, Text Dark, centered
- "SANDBOX MODE • NO REAL MONEY" badge: 24dp below name, Sandbox Badge styling
- Loading spinner: Rotating Primary Blue circle, 48dp diameter, below badge
- Status text: "Initializing..." (Body Small, Text Light)

**Verification Checklist:**
- [ ] Badge clearly visible and persistent
- [ ] Spinner animates smoothly
- [ ] No real money language appears

---

### 3.2 Authentication Screens

#### 3.2.1 Signup Screen

**Layout:**
- App bar: "Create Account" (Title 2), Sandbox Badge (top-right)
- Form section (vertical stack):
  - Full Name input: Placeholder "Enter full name"
  - Phone Number input: Placeholder "+91 98765 43210", masked input
  - PIN input: "Create a 4-digit PIN" (Body Small), 4 PIN input circles
  - Confirm PIN input: "Confirm PIN" (Body Small), 4 PIN input circles
- CTA: "Get ₹10,000 Virtual Balance" (Primary Button, full width)
- Help text below CTA: "Educational simulator. No real money." (Caption, Text Muted)
- Bottom: "Already have an account? Sign In" (centered, Body Medium, Primary Blue underline)

**Sandbox Branding:**
- Persistent Sandbox Badge in top-right
- Help text explicitly mentions "Educational simulator"

---

#### 3.2.2 Signin Screen

**Layout:**
- App bar: "Sign In" (Title 2), Sandbox Badge (top-right)
- Form section:
  - Phone Number input: Placeholder "+91 98765 43210"
  - PIN input: "Enter PIN" (Body Small), 4 PIN input circles
- CTA: "Sign In" (Primary Button, full width)
- Bottom: "New user? Create Account" (centered, Body Medium, Primary Blue underline)
- Error state: Error message in Error Red below failed field

---

#### 3.2.3 Verification Success Screen (after signup)

**Layout:**
- Full screen, centered column
- Checkmark icon: 64dp × 64dp, Success Green
- Headline: "Account Created!" (Headline 1, centered)
- Handle display: "`@username@flowpay`" (Monospace, Title 2, Primary Blue)
- Balance card: "Available Balance: ₹10,000.00" (centered, balanced card component)
- Demo label: "DEMO TRANSACTION — SIMULATED FUNDS ONLY" (Demo Label styling, centered)
- CTA: "Go to Home" (Primary Button, full width)

**Sandbox Branding:**
- Demo label prominently displayed
- "10,000 simulated rupees" text explicitly state fictional currency

---

### 3.3 Home Dashboard Screen

**Layout:**
- **App Bar:** "FlowPay" (Display Large, Primary Blue), Sandbox Badge (top-right corner)
- **Quick Action Cards (horizontal scroll):**
  - "Send Money" (card with send icon, Primary Blue)
  - "Scan QR" (card with QR icon, Primary Blue)
  - "My QR" (card with QR icon, Primary Blue)
  - "Settings" (card with gear icon, Primary Blue)
- **Balance Section:**
  - Balance Card component: "Available Balance: ₹X,XXX.XX" (large monospace amount)
  - Refresh button: Icon button, top-right of card
- **Recent Transactions Section:**
  - Header: "Recent Transactions" (Title 1)
  - List of transaction cards (5 most recent):
    - Each card: Recipient/Sender name (Title 2), amount (Body Large), timestamp (Caption), status badge
    - Tap expands to full transaction details
  - Empty state: "No transactions yet" (Body Medium, Text Muted, centered)

**Sandbox Branding:**
- Persistent Sandbox Badge in top-right app bar
- No real institution branding

---

### 3.4 My QR Screen

**Layout:**
- **App Bar:** "My QR Code" (Title 2), Sandbox Badge (top-right)
- **QR Display Section (centered, vertical stack):**
  - User's FlowPay handle: "`@username@flowpay`" (Headline 1, centered)
  - QR Code: 240dp × 240dp, encodes `flowpay://pay?pa=username@flowpay`
  - Demo label: "DEMO — SIMULATED PAYMENT LINK" (Demo Label styling, centered below QR)
- **Action Buttons (horizontal):**
  - "Share QR" (Primary Button, left)
  - "Copy Link" (Secondary Button, right)
- **Description Text (centered, Body Small):**
  - "Others can scan this QR code to send you money"
  - Disclaimer: "This is a simulated payment link for educational purposes only."

**Sandbox Branding:**
- Persistent Sandbox Badge in top-right app bar
- Demo label below QR code
- Disclaimer text includes educational purpose statement

---

### 3.5 QR Scanner Screen

**Layout:**
- **App Bar:** "Scan QR Code" (Title 2), Back button (left), Sandbox Badge (top-right)
- **Camera Preview:** Full-screen camera feed
- **Scanning Overlay:**
  - Rectangular scanning frame: 240dp × 240dp, Primary Blue border (2dp), corners highlighted
  - Text above frame: "Point your camera at a QR code" (Body Small, Text Light, centered)
  - Text below frame: "Scanning..." (Caption, Primary Blue, animated)
- **Flash Button:** Floating action button (bottom-right, 56dp diameter)
- **Error State (overlay):**
  - Error message: "Invalid QR code. Please try again." (Body Medium, Error Red, centered)
  - Dismiss button: Secondary Button, centered below
- **Success State:**
  - After valid scan: Automatically navigate to Amount Entry screen (see 3.6)

**Sandbox Branding:**
- Persistent Sandbox Badge in top-right
- Overlay text emphasizes demo/educational context

---

### 3.6 Amount & PIN Entry (Bottom Sheet)

**Layout (triggered after QR scan or "Send Money" selection):**
- **Bottom Sheet (20dp padding, standard styling):**
  - **Handle Bar:** Centered, 4dp × 40dp
  - **Recipient Section:**
    - Recipient handle: "`@recipient@flowpay`" (Title 2, centered)
    - Recipient name: "Recipient Name" (Body Medium, Text Muted, centered)
  - **Amount Section:**
    - Label: "Enter Amount" (Body Small, Text Dark)
    - Amount input: Placeholder "₹0.00" (Monospace, Title 1), right-aligned
    - Helper text: "Available: ₹X,XXX.XX" (Caption, Text Muted)
  - **PIN Section:**
    - Label: "Confirm with PIN" (Body Small, Text Dark)
    - PIN input: 4 PIN input circles (unfilled)
  - **Action Buttons (horizontal stack, full width):**
    - Cancel (Secondary Button)
    - Confirm (Primary Button)
  - **Demo Label (centered, below buttons):**
    - "DEMO TRANSACTION — SIMULATED FUNDS ONLY" (Demo Label styling)

**Sandbox Branding:**
- Demo label prominently displayed above action buttons
- Amount field never accepts real money amounts (enforced by validation)

---

### 3.7 Processing Animation Screen

**Layout:**
- Full screen, centered column
- **Animation (1.2 seconds):**
  - Large rotating Primary Blue circle (64dp diameter)
  - Text below: "Processing Payment..." (Body Large, Primary Blue)
  - Sub-text: "Please wait..." (Body Small, Text Muted)
  - Demo label below: "DEMO TRANSACTION" (Demo Label styling)
- **Auto-transition:** After 1.2s, navigate to Demo Receipt screen (3.8)

**Sandbox Branding:**
- Demo label visible during animation
- Text explicitly states "Processing Demo Payment"

---

### 3.8 Demo Receipt Screen (Watermarked)

**Layout:**
- **App Bar:** "Payment Successful" (Title 2), Sandbox Badge (top-right)
- **Status Section (centered, vertical stack):**
  - Checkmark icon: 64dp × 64dp, Success Green
  - "Payment Sent" (Headline 1, centered)
- **Receipt Card (white background, 2dp elevation, 12dp corner radius, 16dp padding):**
  - **Header (separated by 1dp border):**
    - "DEMO RECEIPT" (Label Medium, Demo Label styling, centered)
    - Reference ID: "`SIM-20250204-XYZ123`" (Monospace, Body Small, centered)
  - **Transaction Details (vertical stack, 8dp spacing):**
    - Recipient: "To: @recipient@flowpay" (Body Medium)
    - Amount: "₹X,XXX.00" (Display Large, Success Green, centered)
    - Timestamp: "2025-02-04 14:30:45" (Caption, Text Muted)
  - **Demo Label (centered, 8dp top margin):**
    - "DEMO TRANSACTION — SIMULATED FUNDS ONLY" (Demo Label styling, 1.5x font size for emphasis)
  - **Watermark (background, 20% opacity, diagonal across receipt):**
    - Text: "SANDBOX • DEMO" (rotated -45°, large font, Text Muted)
    - Also add semi-transparent banner across top/bottom: "EDUCATIONAL SIMULATOR — NO REAL MONEY"
- **Action Buttons (full width, stacked):**
  - "Share Receipt" (Primary Button)
  - "Done" (Secondary Button)
  - "Save Receipt" (Tertiary / Text Button)

**Sandbox Branding:**
- **Multiple watermarks and labels:** Diagonal watermark, Demo Label badge, banner text
- Reference ID uses `SIM-` prefix to emphasize simulation
- Demo label large and prominent
- Watermark covers entire receipt at reduced opacity

---

### 3.9 Shared Receipt Image (for sharing)

**Layout (when user taps "Share Receipt"):**
- **Full image dimensions:** 1080px × 1920px (vertical, 9:16 aspect)
- **Background:** White
- **Top Banner (60px height):**
  - Background: Sandbox Badge Bg (`#FEF3C7`)
  - Text: "SANDBOX MODE • NO REAL MONEY" (centered, bold, Sandbox Badge Text color)
  - Icon: Info icon (left of text)
- **Receipt Content (centered, 100px top margin):**
  - FlowPay logo: 80px × 80px
  - Checkmark: 100px × 100px, Success Green
  - "Payment Successful" (Headline 1, centered)
  - Recipient handle: "`@recipient@flowpay`" (Monospace, Body Medium)
  - Amount: "₹X,XXX.00" (Display Large, centered)
  - Reference ID: "`SIM-20250204-XYZ123`" (Monospace, centered)
  - Timestamp: "2025-02-04 14:30:45" (Caption, centered)
- **Middle Section (Demo Label banner, 80px height):**
  - Background: Demo Label Bg (`#FFE4E6`)
  - Text: "DEMO TRANSACTION — SIMULATED FUNDS ONLY" (centered, bold, Demo Label Text color)
  - Repeating diagonal pattern or stripes for added visual emphasis
- **Bottom Watermark (200px height, centered):**
  - Text: "SANDBOX • DEMO" (rotated -45°, very large, 50% opacity, Text Muted)
- **Bottom Banner (120px height):**
  - Background: Surface Gray (`#F3F4F6`)
  - Text: "Educational Simulator | No Real Money | FlowPay v1.0" (centered, Caption, Text Muted)

**Sandbox Branding:**
- Multiple watermarks, banners, and labels to prevent misuse
- Clear disclaimer on top and middle sections

---

### 3.10 FCM Push Notification Layout

**Notification Payload Displayed on Android:**

#### Notification Title & Body
```
Title: "[DEMO] Payment Received"
Body: "Received ₹X,XXX.00 from @sender@flowpay"
```

#### Expanded Notification (BigTextStyle)
```
Title: "[DEMO] Payment Received"
Body: "Received ₹X,XXX.00 from @sender@flowpay
Ref: SIM-20250204-XYZ123
⚠️ SIMULATED FUNDS ONLY"

Big Text (expandable):
"Received ₹X,XXX.00 from @sender@flowpay

Reference: SIM-20250204-XYZ123
Time: 2025-02-04 14:30:45

🎓 Educational Simulator — No Real Money
Your balance has been updated instantly."
```

#### Notification Styling
- **Small Icon:** FlowPay logo or rupee symbol (white on colored background)
- **Large Icon:** 192px × 192px FlowPay logo or success checkmark
- **Color:** Primary Blue (`#2563EB`)
- **Priority:** High (Firebase HIGH priority)
- **Sound:** Default notification sound or custom FlowPay tone
- **Vibration:** 500ms, 100ms pause, 500ms (double vibration)
- **LED (if available):** Primary Blue color

#### Deep Link (Tap Action)
- **Intent URI:** `flowpay://transaction/SIM-20250204-XYZ123`
- **Action:** Open Home Dashboard with transaction details highlighted

#### Additional Data (Optional, in Data Payload)
```json
{
  "transactionId": "SIM-20250204-XYZ123",
  "type": "DEMO_PAYMENT_RECEIVED",
  "amount": "1500.00",
  "senderHandle": "sender@flowpay",
  "timestamp": "2025-02-04T14:30:45Z",
  "disclaimer": "SIMULATED FUNDS ONLY"
}
```

**Sandbox Branding:**
- `[DEMO]` prefix in notification title
- "SIMULATED FUNDS ONLY" in expanded body
- "Educational Simulator" disclaimer in big text section

---

### 3.11 Settings Screen

**Layout:**
- **App Bar:** "Settings" (Title 2), Sandbox Badge (top-right)
- **Account Section:**
  - User Name: "John Doe" (Body Medium)
  - FlowPay Handle: "`@johndoe@flowpay`" (Monospace, Body Small, Primary Blue)
  - Edit button (icon): Right side
- **Security Section:**
  - Change PIN: Clickable item, disclosure arrow
  - Two-Factor Authentication (disabled): Toggle switch (off state)
- **Notifications Section:**
  - Payment Notifications: Toggle switch (on state)
  - Sound: Toggle switch (on state)
- **About Section:**
  - App Version: "FlowPay Simulator v1.0" (Body Small)
  - Disclaimer: "🎓 Educational and Portfolio Project — No Real Money Involved" (Caption, Text Muted, center-aligned)
- **Action Buttons:**
  - "Sign Out" (Secondary Button, full width)
- **Bottom Footer (20dp top margin):**
  - "Built for educational purposes only" (Caption, Text Muted, centered)
  - "© 2025 FlowPay Sandbox" (Caption, Text Muted, centered)

**Sandbox Branding:**
- Persistent Sandbox Badge in top-right
- Disclaimer text in About section
- Footer emphasizes educational purpose

---

## 4. Mandatory Sandbox Badge Placements

**Every screen must include the "SANDBOX MODE • NO REAL MONEY" badge in one of these locations:**

1. **Top-Right Corner (Preferred):** 56dp × 24dp, Sandbox Badge styling
2. **Top-Center (Alternative):** For full-screen flows (e.g., QR Scanner)
3. **Top Bar (App Bar):** Integrated into action area

**Badge Styling:**
- Background: Sandbox Badge Bg (`#FEF3C7`)
- Text: Sandbox Badge Text (`#92400E`), Label Medium (600 weight)
- Padding: 4dp horizontal, 2dp vertical
- Corner Radius: 4dp
- Border: 1dp, `#F59E0B`
- Icon: Info or alert icon (12dp), left of text
- Always visible, non-dismissible

---

## 5. Demo Label Requirements

**Every transaction-related screen must include a demo/sandbox disclaimer:**

- **Demo Receipt Screen:** Large Demo Label banner (1.5x font size)
- **FCM Notification:** "[DEMO]" prefix + "SIMULATED FUNDS ONLY" in body
- **Shared Receipt Image:** Top and middle banners with disclaimers
- **Bottom Sheet (Amount Entry):** Demo Label below action buttons
- **Processing Animation:** Demo label visible

**Demo Label Styling:**
- Background: Demo Label Bg (`#FFE4E6`)
- Text: Demo Label Text (`#BE185D`), Label Medium (600 weight)
- Padding: 6dp horizontal, 3dp vertical
- Corner Radius: 4dp
- Always prominent and readable

---

## 6. Accessibility & Inclusive Design

### 6.1 Color Contrast
- All text meets WCAG AA standard (4.5:1 for body text, 3:1 for large text)
- Error messages not communicated by color alone (always include icon or text label)

### 6.2 Touch Targets
- Minimum touch target: 48dp × 48dp (buttons, interactive elements)
- Minimum 8dp spacing between adjacent touch targets

### 6.3 Text & Legibility
- Minimum font size: 12sp (captions), 14sp (body)
- Maximum text width: 60-80 characters for readability
- Line height: 1.5× font size for body text

### 6.4 Semantic Labels
- All icons have content descriptions: "Send Money", "Scan QR", etc.
- Form fields have associated labels (not just placeholders)
- Badge announces: "Sandbox Mode - No Real Money"

### 6.5 Dark Mode Consideration
- Design supports dark mode (future phase)
- Current color palette designed for light theme
- Dark mode palette to be defined in future iterations

---

## 7. Animation & Micro-interactions

### 7.1 Button States
- **Normal:** No animation
- **Pressed:** 150ms scale-down (0.98x), background color shift
- **Released:** 100ms scale-up back to 1.0x

### 7.2 Loading Animations
- **Spinner:** Continuous rotation, 1 rotation per 1 second, Primary Blue color
- **Pulse:** 1 second fade in/out loop for subtle loading states

### 7.3 Payment Processing
- **1.2-second animation:** Rotating spinner + pulse effect
- **Transition:** Smooth fade-out processing screen, fade-in receipt screen

### 7.4 List Transitions
- **Item Entry:** Slide-in from bottom, 200ms
- **Item Deletion:** Slide-out to left, 200ms, followed by list reflow

### 7.5 Sheet Transitions
- **Bottom Sheet Appear:** Slide-up from bottom, 300ms, with scrim fade-in
- **Bottom Sheet Dismiss:** Slide-down, 250ms, scrim fade-out

---

## 8. Branding Guidelines

### 8.1 FlowPay Logo
- **Logo Mark:** Stylized flowing "F" or wave symbol in Primary Blue
- **Wordmark:** "FlowPay" in Roboto Bold, Primary Blue
- **Minimum Size:** 32dp × 32dp (must remain legible)
- **Clearspace:** 8dp on all sides, no other elements within clearspace
- **Color Variants:** Primary Blue (light background), White (dark background, not applicable here), Monochrome (black/gray, not preferred)

### 8.2 App Icon
- **Shape:** Rounded square, 32dp corner radius
- **Background:** Primary Blue gradient (Primary Blue to Primary Dark Blue)
- **Mark:** Flowing wave symbol or rupee symbol (₹), white, centered
- **Stroke Width:** 2dp for mark lines
- **Drop Shadow:** 4dp blur, 20% black opacity (at app launcher)

### 8.3 Splash Screen
- **Background:** White
- **Logo:** 80dp × 80dp, centered
- **Text:** "FlowPay" (Display Large, Primary Blue)
- **Badge:** "SANDBOX MODE • NO REAL MONEY" (24dp below logo)
- **Spinner:** 48dp rotating circle, Primary Blue, below badge

---

## 9. Error & Empty States

### 9.1 Error States

#### Transaction Failed
- **Icon:** Error circle with exclamation mark (48dp × 48dp, Error Red)
- **Headline:** "Payment Failed" (Headline 1, Error Red)
- **Description:** Specific error message (Body Medium, Text Dark)
- **Action:** "Try Again" (Primary Button) + "Cancel" (Secondary Button)
- **Demo Label:** "DEMO TRANSACTION FAILED — SIMULATED ENVIRONMENT" (Demo Label styling)

#### Network Error
- **Icon:** Broken network/WiFi icon (48dp × 48dp, Error Red)
- **Headline:** "No Connection" (Headline 1, Error Red)
- **Description:** "Please check your internet connection and try again." (Body Medium)
- **Action:** "Retry" (Primary Button)

### 9.2 Empty States

#### No Transactions
- **Icon:** Empty inbox or history icon (64dp × 64dp, Border Gray)
- **Headline:** "No Transactions Yet" (Headline 1, Text Light)
- **Description:** "Start by sending money or scanning a QR code." (Body Medium, Text Muted)
- **Action (optional):** "Send Money" (Secondary Button, centered)

#### No Results (Search/Filter)
- **Icon:** Magnifying glass with question mark (64dp × 64dp, Border Gray)
- **Headline:** "No Results Found" (Headline 1, Text Light)
- **Description:** "Try searching with a different term or filter." (Body Medium, Text Muted)

---

## 10. Responsive Design Notes

- **Target Devices:** Android phones, 6-7 inch screens (1080px × 2400px density, ~400-450 dpi)
- **Landscape Mode:** Not supported in Phase 1 (portrait-only)
- **Safe Areas:** Account for status bar (24dp top), navigation bar (48-56dp bottom)
- **Flexible Layouts:** Use Compose `fillMaxWidth()`, `Spacer()`, and `weight()` for responsive spacing

---

## 11. Summary of Sandbox Branding Requirements

| Screen/Element | Badge | Demo Label | Watermark | Notes |
|---|---|---|---|---|
| Splash Screen | ✓ | — | — | Persistent badge |
| Auth Screens | ✓ | ✓ | — | Help text mentions simulator |
| Home Dashboard | ✓ | — | — | Persistent badge in app bar |
| My QR Screen | ✓ | ✓ | — | Demo label below QR |
| QR Scanner | ✓ | — | — | Persistent badge |
| Amount Entry (Bottom Sheet) | ✓ | ✓ | — | Demo label below actions |
| Processing Animation | ✓ | ✓ | — | Demo label below spinner |
| **Demo Receipt Screen** | ✓ | ✓ | ✓ | **Multiple watermarks** |
| **Shared Receipt Image** | ✓ | ✓ | ✓ | **Top/middle/bottom banners** |
| **FCM Notification** | — | ✓ | — | "[DEMO]" prefix + disclaimer |
| Settings | ✓ | — | ✓ | Disclaimer in About section |

---

## 12. Design QA Checklist

Before development sign-off:

- [ ] All screens include Sandbox Badge in persistent location
- [ ] Demo Labels present on all transaction-related screens
- [ ] Receipt screen has diagonal watermark + banner text
- [ ] Shared receipt image includes top, middle, bottom watermarks
- [ ] FCM notifications include "[DEMO]" prefix and disclaimer
- [ ] All buttons are 48dp × 48dp minimum (touch targets)
- [ ] Text contrast meets WCAG AA (4.5:1 for body)
- [ ] Loading animations loop smoothly
- [ ] No real payment app logos or bank names visible
- [ ] FlowPay branding consistent across all screens
- [ ] Error states include demo context
- [ ] Empty states are helpful and branded

---

**End of Design Specification**
