export default function Icon({ name = "loop", size = 22, ...props }) {
  const paths = {
    loop: (
      <>
        <path d="M12 7 9 4a5 5 0 0 0-7 7l3 3a5 5 0 0 0 7 0l3-3a5 5 0 0 1 7 7 5 5 0 0 1-7 0l-3-3" />
        <path d="m9 13 6-6" />
      </>
    ),
    grid: (
      <>
        <rect x="3" y="3" width="7" height="7" rx="2" />
        <rect x="14" y="3" width="7" height="7" rx="2" />
        <rect x="3" y="14" width="7" height="7" rx="2" />
        <rect x="14" y="14" width="7" height="7" rx="2" />
      </>
    ),
    search: (
      <>
        <circle cx="10.5" cy="10.5" r="6.5" />
        <path d="m16 16 5 5" />
      </>
    ),
    claim: (
      <>
        <path d="M7 3h10l3 3v15H4V3z" />
        <path d="m8 12 3 3 5-6M8 18h8" />
      </>
    ),
    return: (
      <>
        <path d="M20 8v10l-8 4-8-4V8l8-4zM4 8l8 4 8-4M12 12v10" />
        <path d="M8 3H3v5M3 3l5 5" />
      </>
    ),
    plus: <path d="M12 5v14M5 12h14" />,
    arrow: <path d="M4 12h16m-6-6 6 6-6 6" />,
    pin: (
      <>
        <path d="M19 10c0 5-7 11-7 11S5 15 5 10a7 7 0 1 1 14 0Z" />
        <circle cx="12" cy="10" r="2.5" />
      </>
    ),
    clock: (
      <>
        <circle cx="12" cy="12" r="9" />
        <path d="M12 7v5l3 2" />
      </>
    ),
    lock: (
      <>
        <rect x="5" y="10" width="14" height="11" rx="2" />
        <path d="M8 10V7a4 4 0 0 1 8 0v3M12 14v3" />
      </>
    ),
    logout: (
      <>
        <path d="M9 4H4v16h5M9 12h12m-5-5 5 5-5 5" />
      </>
    ),
    refresh: (
      <>
        <path d="M20 8a8 8 0 1 0 0 8M20 3v5h-5" />
      </>
    ),
    close: <path d="m6 6 12 12M6 18 18 6" />,
    phone: (
      <>
        <rect x="6" y="2" width="12" height="20" rx="3" />
        <path d="M10 18h4" />
      </>
    ),
    key: (
      <>
        <circle cx="8" cy="8" r="5" />
        <path d="m11 12 9 9M15 15l3-3M18 18l3-3" />
      </>
    ),
    bag: (
      <>
        <rect x="4" y="7" width="16" height="14" rx="3" />
        <path d="M8 9V6a4 4 0 0 1 8 0v3M8 16h8" />
      </>
    ),
    card: (
      <>
        <rect x="3" y="5" width="18" height="14" rx="3" />
        <circle cx="8" cy="11" r="2" />
        <path d="M5 16h6m3-7h4m-4 4h4" />
      </>
    ),
    laptop: (
      <>
        <rect x="5" y="3" width="14" height="13" rx="2" />
        <path d="M2 20h20l-3-4H5z" />
      </>
    ),
    campus: (
      <>
        <path d="m2 9 10-6 10 6-10 6zM6 12v6l6 3 6-3v-6M22 9v8" />
      </>
    ),
    check: <path d="m5 12 4 4L20 5" />,
  };
  return (
    <svg
      width={size}
      height={size}
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.7"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
      {...props}
    >
      {paths[name] || paths.return}
    </svg>
  );
}
