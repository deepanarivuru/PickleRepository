# Deepa Pickles — Web App (React + Vite + Tailwind + Firebase)

This folder is a complete standalone **browser web app** for **Deepa Pickles**, matching the Android app's design, starter catalog, food photography, INR pricing, and Firestore database schema 1:1.

## Features Included
- **Sign-In Options**: **Email & Password** (sign in, create account, password reset), **Phone Number (OTP)** with `+91` support and invisible reCAPTCHA, and **Google Sign-In**.
- **Customer Storefront**: Responsive grid with Veg/Non-Veg & spice filters, search, photorealistic pickle imagery, 250g / 500g / 1kg jar picker, Cart with free delivery above ₹999, Checkout, and live Order Tracking timeline.
- **Owner Backend Dashboard** *(unlocked for verified `narivurudeepa2000@gmail.com`)*: KPI revenue cards, Veg vs Non-Veg sales split bar, live order fulfillment with **Pack & Deduct** stock batching, Add/Edit/Delete jars, quick stock controls, and **Seed Starter Catalog**.

---

## 1. Enable Auth Providers & Get Web Keys in Firebase Console
Open your Firebase project **`gen-lang-client-0165925206`**:
1. Go to **Authentication → Sign-in method** and enable:
   - **Email/Password**
   - **Phone** *(for OTP sign-in — you can also add test phone numbers for free testing!)*
   - **Google** *(already enabled)*
2. Go to **Authentication → Settings → Authorized domains** and make sure your hosting domain (e.g., `localhost`, your Vercel/Netlify/Firebase domain) is listed.
3. Go to **Project Settings → Your apps → Add app → Web (`</>`)**, register `Deepa Pickles Web`, and copy `apiKey` and `appId`.

## 2. Configure Environment Variables
```bash
cd web
cp .env.example .env
```
Paste your `VITE_FIREBASE_API_KEY` and `VITE_FIREBASE_APP_ID` into `.env`. All other values (`projectId`, named `databaseId`, `OWNER_EMAIL`) are already pre-filled so the web app shares the **exact same live Firestore database** as your Android app!

## 3. Run Locally
```bash
npm install
npm run dev
```
Open `http://localhost:5173` in your browser.

## 4. Deploy to Get a Public Website Link
- **Firebase Hosting**:
  ```bash
  npm run build
  firebase init hosting   # choose public folder: dist, SPA rewrite: yes
  firebase deploy --only hosting
  ```
- **Or Vercel / Netlify**: Push this repo to GitHub, import the **`web/`** directory as the Root Directory, set the `VITE_FIREBASE_*` environment variables, and deploy!
