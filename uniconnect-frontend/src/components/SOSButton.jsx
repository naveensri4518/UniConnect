import { useEffect, useState } from 'react';
import { PhoneCall, X } from 'lucide-react';

// Campus contacts come from uniconnect-frontend/.env.local (see .env.example). Only verified numbers belong there.
// A contact with no value is left out, so students never see a made-up or placeholder number.
// This modal does not contact anyone automatically.
const ALL_CONTACTS = [
  { label: 'Campus counseling line', detail: import.meta.env.VITE_SOS_COUNSELING },
  { label: 'Campus security', detail: import.meta.env.VITE_SOS_SECURITY },
  { label: 'Student welfare office', detail: import.meta.env.VITE_SOS_WELFARE },
];
const SUPPORT_CONTACTS = ALL_CONTACTS.filter((c) => c.detail && c.detail.trim());
const MISSING_COUNT = ALL_CONTACTS.length - SUPPORT_CONTACTS.length;

export default function SOSButton() {
  const [open, setOpen] = useState(false);

  // Other screens (for example the urgent-help banner) can open this modal with a window event.
  useEffect(() => {
    const openFromEvent = () => setOpen(true);
    window.addEventListener('uniconnect:open-sos', openFromEvent);
    return () => window.removeEventListener('uniconnect:open-sos', openFromEvent);
  }, []);

  useEffect(() => {
    if (!open) return undefined;
    const onKey = (e) => e.key === 'Escape' && setOpen(false);
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [open]);

  return (
    <>
      <button type="button" className="sos-button" onClick={() => setOpen(true)}>
        SOS · Get help now
      </button>

      {open && (
        <div className="modal-backdrop" onClick={() => setOpen(false)}>
          <div
            className="modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="sos-title"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="modal-head">
              <h2 id="sos-title">Get help now</h2>
              <button type="button" className="icon-button" aria-label="Close" onClick={() => setOpen(false)}>
                <X size={18} />
              </button>
            </div>
            <p className="modal-text">
              If you are in immediate danger, contact local emergency services right away.
              The contacts below are campus support lines. They do not connect automatically.
            </p>
            {SUPPORT_CONTACTS.length > 0 ? (
              <ul className="contact-list">
                {SUPPORT_CONTACTS.map((c) => (
                  <li key={c.label} className="contact-item">
                    <PhoneCall size={16} aria-hidden="true" />
                    <div>
                      <strong>{c.label}</strong>
                      <div className="contact-detail">{c.detail}</div>
                    </div>
                  </li>
                ))}
              </ul>
            ) : (
              <p className="modal-text">
                Visit the Student Services office, or ask a warden or faculty member to connect you with campus
                counseling or security.
              </p>
            )}
            {import.meta.env.DEV && MISSING_COUNT > 0 && (
              <p className="field-hint dev-note">
                Developer note: {MISSING_COUNT} campus contact{MISSING_COUNT > 1 ? 's are' : ' is'} not configured.
                Set VITE_SOS_* in uniconnect-frontend/.env.local. This note does not appear in production builds.
              </p>
            )}
          </div>
        </div>
      )}
    </>
  );
}
