import { configureStore } from '@reduxjs/toolkit';
import promoReducer from '../features/promo/promoSlice';
import checkoutReducer from '../features/checkout/checkoutSlice';

export const store = configureStore({
  reducer: {
    promo: promoReducer,
    checkout: checkoutReducer
  }
});
