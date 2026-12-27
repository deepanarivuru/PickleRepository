import { initializeApp } from "firebase/app";
import { getAuth, GoogleAuthProvider } from "firebase/auth";
import { getFirestore } from "firebase/firestore";

const firebaseConfig = {
  apiKey: import.meta.env.VITE_FIREBASE_API_KEY,
  authDomain: import.meta.env.VITE_FIREBASE_AUTH_DOMAIN,
  projectId: import.meta.env.VITE_FIREBASE_PROJECT_ID,
  storageBucket: import.meta.env.VITE_FIREBASE_STORAGE_BUCKET,
  messagingSenderId: import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID,
  appId: import.meta.env.VITE_FIREBASE_APP_ID,
};

export const OWNER_EMAIL = (
  import.meta.env.VITE_OWNER_EMAIL || "narivurudeepa2000@gmail.com"
).toLowerCase();

export const DATABASE_ID =
  import.meta.env.VITE_FIREBASE_DATABASE_ID ||
  "ai-studio-android-deepapic-f946062d-262d-481a-9a88-f5e69ed0605e";

export const isFirebaseConfigured = Boolean(
  firebaseConfig.apiKey &&
    firebaseConfig.apiKey !== "YOUR_WEB_API_KEY" &&
    firebaseConfig.appId &&
    firebaseConfig.appId !== "YOUR_WEB_APP_ID"
);

export const app = initializeApp(firebaseConfig);
export const auth = getAuth(app);
export const db = getFirestore(app, DATABASE_ID);
export const googleProvider = new GoogleAuthProvider();
