import { useEffect } from 'react';
import { useDispatch } from 'react-redux';
import { fetchPromo } from './promoSlice';

const POLL_INTERVAL_MS = 2000;

// Waits for each response before scheduling the next request, so a slow
// service is never hit with overlapping polls.
export function usePromoPolling(code) {
  const dispatch = useDispatch();

  useEffect(() => {
    let timerId;
    let stopped = false;

    const poll = async () => {
      await dispatch(fetchPromo(code));
      if (!stopped) {
        timerId = setTimeout(poll, POLL_INTERVAL_MS);
      }
    };
    poll();

    return () => {
      stopped = true;
      clearTimeout(timerId);
    };
  }, [dispatch, code]);
}
