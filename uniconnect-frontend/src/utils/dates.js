// Formats a "2026-12-15" date string for display, for example "Tue, Dec 15".
// The time part is pinned to midnight local time so the day never shifts across time zones.
export function formatSlotDate(isoDate) {
  const date = new Date(`${isoDate}T00:00:00`);
  return new Intl.DateTimeFormat(undefined, { weekday: 'short', month: 'short', day: 'numeric' }).format(date);
}

// Groups slots by their date, keeping the order the server sent them in.
export function groupSlotsByDate(slots) {
  const groups = [];
  for (const slot of slots) {
    const last = groups[groups.length - 1];
    if (last && last.date === slot.date) last.slots.push(slot);
    else groups.push({ date: slot.date, slots: [slot] });
  }
  return groups;
}
