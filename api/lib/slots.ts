const SESSION_BLOCKS = [
  { startHour: 10, endHour: 13 },
  { startHour: 17, endHour: 20 },
] as const;

const INACTIVE = new Set(["CANCELLED", "REFUNDED", "NO_SHOW"]);

export function weekdayForDate(date: string) {
  return new Date(`${date}T12:00:00+05:30`)
    .toLocaleDateString("en-US", { weekday: "long", timeZone: "Asia/Kolkata" })
    .toLowerCase();
}

export function slotMillis(date: string, hour: number, minute: number) {
  return new Date(
    `${date}T${String(hour).padStart(2, "0")}:${String(minute).padStart(2, "0")}:00+05:30`,
  ).getTime();
}

export function slotsForDay(
  workDays: string[],
  date: string,
  bookedStarts: number[],
  now = Date.now(),
) {
  if (!workDays.includes(weekdayForDate(date))) {
    return [];
  }
  const booked = new Set(bookedStarts);
  return SESSION_BLOCKS.flatMap(({ startHour, endHour }) => {
    const slots = [];
    for (let minutes = startHour * 60; minutes + 15 <= endHour * 60; minutes += 15) {
      const startMillis = slotMillis(date, Math.floor(minutes / 60), minutes % 60);
      slots.push({
        startMillis,
        endMillis: startMillis + 15 * 60_000,
        available: startMillis > now && !booked.has(startMillis),
      });
    }
    return slots;
  });
}

export function isActiveStatus(status: string) {
  return !INACTIVE.has(status);
}

export function dateFromMillis(millis: number) {
  return new Date(millis).toLocaleDateString("en-CA", { timeZone: "Asia/Kolkata" });
}
