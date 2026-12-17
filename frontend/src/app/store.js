import { configureStore } from '@reduxjs/toolkit';
import waitlistReducer from '../features/waitlist/waitlistSlice';
import waitTimeReducer from '../features/waitTime/waitTimeSlice';

export const store = configureStore({
  reducer: {
    waitlist: waitlistReducer,
    waitTime: waitTimeReducer
  }
});
