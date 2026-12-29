import { DEMO } from "../demo.js";

export default function DemoBanner() {
  if (!DEMO) return null;
  return (
    <p className="demo-banner" role="note">
      Demo with made-up data. This is a student project, not a real bank. Do not enter real personal details or passwords.
    </p>
  );
}
