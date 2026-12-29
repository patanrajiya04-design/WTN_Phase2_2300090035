// Neoclassical decorations drawn as SVG. They are decoration only, so screen readers skip them.

export function Laurel({ size = 72 }) {
  const leaves = [20, 42, 64, 86, 108, 130, 152];
  const branch = (
    <g>
      {leaves.map((angle) => (
        <g key={angle} transform={`rotate(${angle} 50 50)`}>
          <ellipse cx="46" cy="88" rx="7" ry="2.8" transform="rotate(28 46 88)" />
          <ellipse cx="54" cy="88" rx="7" ry="2.8" transform="rotate(-28 54 88)" opacity="0.7" />
        </g>
      ))}
    </g>
  );
  return (
    <svg className="laurel" width={size} height={size} viewBox="0 0 100 100" aria-hidden="true" fill="currentColor">
      {branch}
      <g transform="translate(100 0) scale(-1 1)">{branch}</g>
      <text x="50" y="61" textAnchor="middle" fontFamily="Cinzel, serif" fontSize="32">W</text>
    </svg>
  );
}

export function Pediment() {
  return (
    <svg className="pediment" viewBox="0 0 600 110" aria-hidden="true" fill="none" stroke="currentColor">
      <path d="M8 96 L300 8 L592 96 Z" strokeWidth="2" />
      <path d="M52 88 L300 22 L548 88 Z" strokeWidth="1" />
      <circle cx="300" cy="62" r="15" strokeWidth="1.5" />
      <path d="M300 50 l4 8 8 4 -8 4 -4 8 -4 -8 -8 -4 8 -4 Z" fill="currentColor" stroke="none" />
      <path d="M2 102 H598 M2 108 H598" strokeWidth="1.5" />
    </svg>
  );
}

export function Column() {
  return (
    <div className="column" aria-hidden="true">
      <span className="capital" />
      <span className="shaft" />
      <span className="base" />
    </div>
  );
}
