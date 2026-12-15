import { Check } from 'lucide-react';

export function evaluatePassword(password = '') {
  const checks = {
    length: password.length >= 8,
    upper: /[A-Z]/.test(password),
    lower: /[a-z]/.test(password),
    number: /\d/.test(password),
  };
  const passedCount = Object.values(checks).filter(Boolean).length;
  return { checks, passedCount, isStrong: passedCount === 4 };
}

export default function PasswordStrength({ password }) {
  if (!password) return null;
  const { checks, passedCount } = evaluatePassword(password);

  return (
    <div className="mt-2.5 space-y-2">
      <div className="grid grid-cols-4 gap-1.5">
        {[1, 2, 3, 4].map((step) => (
          <div
            key={step}
            className={`h-1.5 rounded-full transition ${
              passedCount >= step
                ? passedCount === 4
                  ? 'bg-emerald-500'
                  : passedCount >= 2
                  ? 'bg-amber-500'
                  : 'bg-rose-500'
                : 'bg-slate-200 dark:bg-slate-800'
            }`}
          />
        ))}
      </div>
      <div className="grid grid-cols-2 gap-1 text-[11px] text-slate-500">
        <Rule met={checks.length} label="8+ characters" />
        <Rule met={checks.upper} label="Uppercase letter" />
        <Rule met={checks.lower} label="Lowercase letter" />
        <Rule met={checks.number} label="At least 1 number" />
      </div>
    </div>
  );
}

function Rule({ met, label }) {
  return (
    <span
      className={`inline-flex items-center gap-1 ${
        met ? 'text-emerald-600 dark:text-emerald-400 font-medium' : ''
      }`}
    >
      <Check className={`h-3 w-3 ${met ? 'opacity-100' : 'opacity-30'}`} />
      {label}
    </span>
  );
}
