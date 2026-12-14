import { CalendarCheck, Mail, MapPin } from 'lucide-react';
import { formatSlotDate, groupSlotsByDate } from '../utils/dates.js';

const ROLE_LABELS = { PRIMARY: 'Primary need', SECONDARY: 'Secondary need' };
const ROLE_TONES = { PRIMARY: 'lavender', SECONDARY: 'sage' };

/**
 * One recommended department with its open time slots.
 * item is a RoutedDepartment from POST /api/routing/plan. It does not call the API itself.
 */
export default function AppointmentCard({ item, selectedSlotId, onSelect, disabled }) {
  const { department, reservation, slots } = item;
  const days = groupSlotsByDate(slots);

  return (
    <article className={`dept-card tone-${ROLE_TONES[item.needRole] ?? 'sand'}`} aria-label={department.name}>
      <header className="dept-head">
        <span className="pill pill-calm">{ROLE_LABELS[item.needRole] ?? item.needRole}</span>
        {department.category && <span className="dept-category">{department.category}</span>}
      </header>

      <h3 className="dept-name">{department.name}</h3>
      <p className="dept-need">For: {item.needLabel}</p>

      <ul className="dept-meta">
        {department.location && (
          <li><MapPin size={14} aria-hidden="true" /> {department.location}</li>
        )}
        {department.contactEmail && (
          <li>
            <Mail size={14} aria-hidden="true" />{' '}
            <a href={`mailto:${department.contactEmail}`}>{department.contactEmail}</a>
          </li>
        )}
      </ul>

      <p className="dept-reason">{item.reason}</p>

      {reservation ? (
        <div className="reserved-box" role="status">
          <CalendarCheck size={18} aria-hidden="true" />
          <div>
            <strong>Reserved: {formatSlotDate(reservation.date)}, {reservation.timeWindow}</strong>
            <div className="field-hint">
              {reservation.appointmentId} · Status: {reservation.status}. The department confirms it later.
            </div>
          </div>
        </div>
      ) : slots.length === 0 ? (
        <p className="field-hint">No open times right now. Check back soon.</p>
      ) : (
        <div className="slot-picker" role="radiogroup" aria-label={`Times for ${department.name}`}>
          {days.map((day) => (
            <div key={day.date} className="slot-day">
              <span className="slot-date">{formatSlotDate(day.date)}</span>
              <div className="slot-row">
                {day.slots.map((slot) => {
                  const selected = selectedSlotId === slot.slotId;
                  return (
                    <button
                      key={slot.slotId}
                      type="button"
                      role="radio"
                      aria-checked={selected}
                      disabled={disabled}
                      className={`slot-pill ${selected ? 'selected' : ''}`}
                      // Clicking the chosen time again clears it.
                      onClick={() => onSelect(selected ? null : slot.slotId)}
                    >
                      {slot.timeWindow}
                    </button>
                  );
                })}
              </div>
            </div>
          ))}
        </div>
      )}
    </article>
  );
}
