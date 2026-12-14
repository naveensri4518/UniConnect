import { Link } from 'react-router-dom';
import { Sparkles } from 'lucide-react';
import SOSButton from './SOSButton.jsx';
import { useCase } from '../context/CaseContext.jsx';

export default function Header() {
  const { isAuthenticated } = useCase();

  return (
    <header className="site-header">
      <div className="brand">
        <span className="brand-mark">
          <Sparkles size={18} aria-hidden="true" />
          UniConnect
        </span>
        <span className="brand-sub">Anonymous-First Student Support</span>
      </div>
      <nav className="header-actions" aria-label="Account">
        <Link className="header-link" to={isAuthenticated ? '/tracker' : '/login'}>
          {isAuthenticated ? 'My cases' : 'Sign in'}
        </Link>
        <SOSButton />
      </nav>
    </header>
  );
}
