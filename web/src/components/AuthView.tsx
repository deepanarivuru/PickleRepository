import { useEffect, useRef, useState } from "react";
import {
  createUserWithEmailAndPassword,
  RecaptchaVerifier,
  sendPasswordResetEmail,
  signInWithEmailAndPassword,
  signInWithPhoneNumber,
  signInWithPopup,
  updateProfile,
  type ConfirmationResult,
} from "firebase/auth";
import {
  AlertCircle,
  Loader2,
  Mail,
  Phone,
  ShieldCheck,
  Truck,
  UtensilsCrossed,
} from "lucide-react";
import { auth, googleProvider, isFirebaseConfigured } from "../lib/firebase";

type AuthTab = "email" | "phone";

export function AuthView() {
  const [tab, setTab] = useState<AuthTab>("email");
  const [isSignUp, setIsSignUp] = useState(false);

  // Email/Password state
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");

  // Phone OTP state
  const [countryCode, setCountryCode] = useState("+91");
  const [phoneNumber, setPhoneNumber] = useState("");
  const [otpCode, setOtpCode] = useState("");
  const [confirmationResult, setConfirmationResult] =
    useState<ConfirmationResult | null>(null);
  const recaptchaContainerRef = useRef<HTMLDivElement | null>(null);
  const recaptchaRef = useRef<RecaptchaVerifier | null>(null);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [info, setInfo] = useState<string | null>(null);

  useEffect(() => {
    return () => {
      recaptchaRef.current?.clear();
      recaptchaRef.current = null;
    };
  }, []);

  const ensureRecaptcha = () => {
    if (recaptchaRef.current) return recaptchaRef.current;
    if (!recaptchaContainerRef.current) {
      throw new Error("reCAPTCHA container not ready. Please try again.");
    }
    const verifier = new RecaptchaVerifier(auth, recaptchaContainerRef.current, {
      size: "invisible",
    });
    recaptchaRef.current = verifier;
    return verifier;
  };

  const handleEmailSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setInfo(null);
    if (!email.trim() || password.length < 6) {
      setError("Enter a valid email and password (at least 6 characters).");
      return;
    }
    setLoading(true);
    try {
      if (isSignUp) {
        const cred = await createUserWithEmailAndPassword(
          auth,
          email.trim(),
          password
        );
        if (fullName.trim()) {
          await updateProfile(cred.user, { displayName: fullName.trim() });
        }
      } else {
        await signInWithEmailAndPassword(auth, email.trim(), password);
      }
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message.replace("Firebase: ", "")
          : "Authentication failed."
      );
    } finally {
      setLoading(false);
    }
  };

  const handleResetPassword = async () => {
    setError(null);
    setInfo(null);
    if (!email.trim()) {
      setError("Enter your email address first to receive a reset link.");
      return;
    }
    try {
      await sendPasswordResetEmail(auth, email.trim());
      setInfo("Password reset link sent to your email.");
    } catch (err) {
      setError(
        err instanceof Error ? err.message.replace("Firebase: ", "") : "Could not send reset email."
      );
    }
  };

  const handleSendOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setInfo(null);
    const digits = phoneNumber.replace(/\D/g, "");
    if (digits.length < 10) {
      setError("Enter a valid 10-digit mobile number.");
      return;
    }
    setLoading(true);
    try {
      const verifier = ensureRecaptcha();
      const fullPhone = `${countryCode}${digits}`;
      const result = await signInWithPhoneNumber(auth, fullPhone, verifier);
      setConfirmationResult(result);
      setInfo(`OTP sent to ${fullPhone}.`);
    } catch (err) {
      recaptchaRef.current?.clear();
      recaptchaRef.current = null;
      setError(
        err instanceof Error
          ? err.message.replace("Firebase: ", "")
          : "Failed to send OTP. Ensure Phone Auth is enabled in Firebase Console."
      );
    } finally {
      setLoading(false);
    }
  };

  const handleVerifyOtp = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    if (!confirmationResult || otpCode.trim().length < 6) {
      setError("Enter the 6-digit OTP code.");
      return;
    }
    setLoading(true);
    try {
      await confirmationResult.confirm(otpCode.trim());
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message.replace("Firebase: ", "")
          : "Invalid OTP code. Please try again."
      );
    } finally {
      setLoading(false);
    }
  };

  const handleGoogleSignIn = async () => {
    setError(null);
    setInfo(null);
    setLoading(true);
    try {
      await signInWithPopup(auth, googleProvider);
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message.replace("Firebase: ", "")
          : "Google Sign-In failed."
      );
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-cream lg:grid lg:grid-cols-2">
      {/* Left Hero Column */}
      <div className="relative flex min-h-[260px] flex-col justify-end overflow-hidden bg-espresso p-8 text-white lg:min-h-screen lg:p-14">
        <img
          src="/images/hero_pickles.jpg"
          alt="Deepa Pickles handmade jars spread"
          className="absolute inset-0 h-full w-full object-cover opacity-80"
        />
        <div className="absolute inset-0 bg-gradient-to-t from-espresso via-espresso/60 to-espresso/20" />
        <div className="relative z-10 max-w-lg">
          <span className="inline-block rounded-full bg-turmeric px-3.5 py-1 text-[11px] font-bold uppercase tracking-wider text-white shadow">
            Est. Homemade Kitchen
          </span>
          <h1 className="mt-4 font-display text-4xl font-bold leading-tight sm:text-5xl">
            Deepa Pickles
          </h1>
          <p className="mt-3 text-base text-white/90 sm:text-lg">
            Small-batch Andhra vegetarian &amp; non-vegetarian pickles handcrafted in pure
            cold-pressed sesame oil.
          </p>
          <div className="mt-8 hidden space-y-3 border-t border-white/20 pt-6 sm:block">
            <div className="flex items-center gap-3 text-sm text-white/90">
              <UtensilsCrossed className="h-4 w-4 text-turmeric" />
              Mango Avakai, Boneless Chicken, Coastal Prawn &amp; Gongura Mutton
            </div>
            <div className="flex items-center gap-3 text-sm text-white/90">
              <ShieldCheck className="h-4 w-4 text-turmeric" />
              Zero preservatives — sun-dried Guntur chilies &amp; fresh garlic
            </div>
            <div className="flex items-center gap-3 text-sm text-white/90">
              <Truck className="h-4 w-4 text-turmeric" />
              Live order tracking &amp; owner inventory dashboard synced in real time
            </div>
          </div>
        </div>
      </div>

      {/* Right Auth Card Column */}
      <div className="flex items-center justify-center p-6 sm:p-10 lg:p-14">
        <div className="w-full max-w-md rounded-3xl border border-[#EAE0D2] bg-white p-6 shadow-sm sm:p-8">
          <h2 className="font-display text-2xl font-bold text-espresso">
            Welcome back
          </h2>
          <p className="mt-1 text-sm text-spice">
            Sign in with your email, phone number, or Google account.
          </p>

          {!isFirebaseConfigured && (
            <div className="mt-4 flex items-start gap-2 rounded-xl border border-amber-300 bg-amber-50 p-3 text-xs text-amber-900">
              <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" />
              <div>
                Copy <strong>.env.example</strong> to <strong>.env</strong> and add your
                Firebase Web App keys to activate sign-in and live Firestore sync.
              </div>
            </div>
          )}

          {/* Email / Phone Switcher */}
          <div className="mt-5 grid grid-cols-2 rounded-2xl bg-sand/70 p-1">
            <button
              type="button"
              onClick={() => {
                setTab("email");
                setError(null);
                setInfo(null);
              }}
              className={`flex items-center justify-center gap-2 rounded-xl py-2.5 text-sm font-semibold transition ${
                tab === "email"
                  ? "bg-white text-crimson shadow-sm"
                  : "text-spice hover:text-espresso"
              }`}
            >
              <Mail className="h-4 w-4" />
              Email
            </button>
            <button
              type="button"
              onClick={() => {
                setTab("phone");
                setError(null);
                setInfo(null);
              }}
              className={`flex items-center justify-center gap-2 rounded-xl py-2.5 text-sm font-semibold transition ${
                tab === "phone"
                  ? "bg-white text-crimson shadow-sm"
                  : "text-spice hover:text-espresso"
              }`}
            >
              <Phone className="h-4 w-4" />
              Phone OTP
            </button>
          </div>

          {error && (
            <div className="mt-4 rounded-xl bg-red-50 px-3.5 py-2.5 text-xs font-medium text-red-700">
              {error}
            </div>
          )}
          {info && (
            <div className="mt-4 rounded-xl bg-emerald-50 px-3.5 py-2.5 text-xs font-medium text-curry">
              {info}
            </div>
          )}

          {tab === "email" ? (
            <form onSubmit={handleEmailSubmit} className="mt-5 space-y-3.5">
              {isSignUp && (
                <div>
                  <label className="mb-1 block text-xs font-semibold text-spice">
                    Full Name
                  </label>
                  <input
                    type="text"
                    value={fullName}
                    onChange={(e) => setFullName(e.target.value)}
                    placeholder="Deepa Rao"
                    className="w-full rounded-xl border border-[#DBCBB8] px-3.5 py-2.5 text-sm outline-none focus:border-crimson"
                    required
                  />
                </div>
              )}
              <div>
                <label className="mb-1 block text-xs font-semibold text-spice">
                  Email Address
                </label>
                <input
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="you@example.com"
                  className="w-full rounded-xl border border-[#DBCBB8] px-3.5 py-2.5 text-sm outline-none focus:border-crimson"
                  required
                />
              </div>
              <div>
                <label className="mb-1 block text-xs font-semibold text-spice">
                  Password
                </label>
                <input
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Minimum 6 characters"
                  className="w-full rounded-xl border border-[#DBCBB8] px-3.5 py-2.5 text-sm outline-none focus:border-crimson"
                  required
                />
              </div>

              {!isSignUp && (
                <div className="text-right">
                  <button
                    type="button"
                    onClick={handleResetPassword}
                    className="text-xs font-semibold text-crimson hover:underline"
                  >
                    Forgot password?
                  </button>
                </div>
              )}

              <button
                type="submit"
                disabled={loading}
                className="flex w-full items-center justify-center gap-2 rounded-xl bg-crimson py-3 text-sm font-bold text-white transition hover:bg-[#8E2322] disabled:opacity-60"
              >
                {loading && <Loader2 className="h-4 w-4 animate-spin" />}
                {isSignUp ? "Create Account" : "Sign In with Email"}
              </button>

              <p className="text-center text-xs text-spice">
                {isSignUp ? "Already have an account?" : "New to Deepa Pickles?"}{" "}
                <button
                  type="button"
                  onClick={() => {
                    setIsSignUp((v) => !v);
                    setError(null);
                  }}
                  className="font-bold text-crimson hover:underline"
                >
                  {isSignUp ? "Sign In" : "Create Account"}
                </button>
              </p>
            </form>
          ) : !confirmationResult ? (
            <form onSubmit={handleSendOtp} className="mt-5 space-y-3.5">
              <div>
                <label className="mb-1 block text-xs font-semibold text-spice">
                  Mobile Number
                </label>
                <div className="flex gap-2">
                  <select
                    value={countryCode}
                    onChange={(e) => setCountryCode(e.target.value)}
                    aria-label="Country code"
                    className="rounded-xl border border-[#DBCBB8] bg-white px-2.5 py-2.5 text-sm font-semibold outline-none focus:border-crimson"
                  >
                    <option value="+91">🇮🇳 +91</option>
                    <option value="+1">🇺🇸 +1</option>
                    <option value="+44">🇬🇧 +44</option>
                  </select>
                  <input
                    type="tel"
                    value={phoneNumber}
                    onChange={(e) =>
                      setPhoneNumber(e.target.value.replace(/\D/g, "").slice(0, 10))
                    }
                    placeholder="9876543210"
                    className="w-full rounded-xl border border-[#DBCBB8] px-3.5 py-2.5 text-sm outline-none focus:border-crimson"
                    required
                  />
                </div>
              </div>
              <button
                type="submit"
                disabled={loading}
                className="flex w-full items-center justify-center gap-2 rounded-xl bg-crimson py-3 text-sm font-bold text-white transition hover:bg-[#8E2322] disabled:opacity-60"
              >
                {loading && <Loader2 className="h-4 w-4 animate-spin" />}
                Send OTP
              </button>
              <p className="text-center text-[11px] text-spice">
                We’ll send a 6-digit verification code via SMS.
              </p>
            </form>
          ) : (
            <form onSubmit={handleVerifyOtp} className="mt-5 space-y-3.5">
              <div>
                <label className="mb-1 block text-xs font-semibold text-spice">
                  Enter 6-Digit OTP
                </label>
                <input
                  type="text"
                  inputMode="numeric"
                  value={otpCode}
                  onChange={(e) =>
                    setOtpCode(e.target.value.replace(/\D/g, "").slice(0, 6))
                  }
                  placeholder="123456"
                  className="w-full rounded-xl border border-[#DBCBB8] px-3.5 py-2.5 text-center text-lg font-bold tracking-[0.4em] outline-none focus:border-crimson"
                  required
                />
              </div>
              <button
                type="submit"
                disabled={loading}
                className="flex w-full items-center justify-center gap-2 rounded-xl bg-crimson py-3 text-sm font-bold text-white transition hover:bg-[#8E2322] disabled:opacity-60"
              >
                {loading && <Loader2 className="h-4 w-4 animate-spin" />}
                Verify &amp; Sign In
              </button>
              <button
                type="button"
                onClick={() => {
                  setConfirmationResult(null);
                  setOtpCode("");
                }}
                className="w-full text-center text-xs font-semibold text-spice hover:underline"
              >
                Change phone number
              </button>
            </form>
          )}

          {/* Divider + Google Sign-In */}
          <div className="my-5 flex items-center gap-3 text-xs text-spice">
            <div className="h-px flex-1 bg-[#EAE0D2]" />
            <span>or continue with</span>
            <div className="h-px flex-1 bg-[#EAE0D2]" />
          </div>
          <button
            type="button"
            onClick={handleGoogleSignIn}
            disabled={loading}
            className="flex w-full items-center justify-center gap-2.5 rounded-xl border border-[#DBCBB8] bg-white py-2.5 text-sm font-semibold text-espresso transition hover:bg-sand/40 disabled:opacity-60"
          >
            <svg className="h-4 w-4" viewBox="0 0 24 24" aria-hidden="true">
              <path
                fill="#EA4335"
                d="M12 10.2v3.9h5.5c-.2 1.3-1.5 3.9-5.5 3.9-3.3 0-6-2.7-6-6s2.7-6 6-6c1.9 0 3.1.8 3.9 1.5l2.6-2.5C16.8 3.4 14.6 2.5 12 2.5 6.8 2.5 2.5 6.8 2.5 12s4.3 9.5 9.5 9.5c5.5 0 9.1-3.9 9.1-9.3 0-.6-.1-1.1-.2-1.6H12z"
              />
            </svg>
            Continue with Google
          </button>

          <div ref={recaptchaContainerRef} />
        </div>
      </div>
    </div>
  );
}
