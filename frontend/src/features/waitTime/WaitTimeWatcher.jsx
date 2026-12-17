import React, { useEffect } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { fetchWaitTime } from './waitTimeSlice';

const POLL_INTERVAL_MS = 3000;

export default function WaitTimeWatcher({ waitlistId }) {
  const dispatch = useDispatch();
  const { estimatedMinutes, status } = useSelector((state) => state.waitTime);

  useEffect(() => {
    dispatch(fetchWaitTime(waitlistId));

    const intervalId = setInterval(() => {
      dispatch(fetchWaitTime(waitlistId));
    }, POLL_INTERVAL_MS);

    return () => clearInterval(intervalId);
  }, [dispatch, waitlistId]);

  return (
    <div>
      <h2>Wait Time Watcher</h2>
      <p>Watching waitlist entry ID: {waitlistId}</p>
      {status === 'loading' && estimatedMinutes === null && <p>Loading...</p>}
      <p>Estimated wait: {estimatedMinutes ?? '-'} minutes</p>
    </div>
  );
}
