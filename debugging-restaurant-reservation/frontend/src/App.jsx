import React, { useState } from 'react';
import WaitlistPanel from './features/waitlist/WaitlistPanel';
import WaitTimeWatcher from './features/waitTime/WaitTimeWatcher';

export default function App() {
  const [watchedWaitlistId, setWatchedWaitlistId] = useState(1);

  return (
    <div style={{ fontFamily: 'sans-serif', maxWidth: 900, margin: '0 auto', padding: 24 }}>
      <h1>Host Podium — Waitlist</h1>
      <WaitlistPanel onSelect={setWatchedWaitlistId} />
      <hr style={{ margin: '32px 0' }} />
      <WaitTimeWatcher waitlistId={watchedWaitlistId} />
    </div>
  );
}
