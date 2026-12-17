import React, { useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { codeSelected, createPromo } from './promoSlice';
import { usePromoPolling } from './usePromoPolling';

export default function PromoPanel() {
  const dispatch = useDispatch();
  const { code, details, error, createError } = useSelector((state) => state.promo);
  const [codeInput, setCodeInput] = useState(code);
  const [limit, setLimit] = useState(20);

  usePromoPolling(code);

  const enteredCode = codeInput.trim().toUpperCase();

  return (
    <section>
      <h2>Promo code</h2>
      <div className="row">
        <label>
          Code
          <input value={codeInput} onChange={(e) => setCodeInput(e.target.value)} />
        </label>
        <button disabled={!enteredCode} onClick={() => dispatch(codeSelected(enteredCode))}>
          View
        </button>
        <label>
          Limit
          <input type="number" min="1" value={limit} onChange={(e) => setLimit(Number(e.target.value))} />
        </label>
        <button
          disabled={!enteredCode}
          onClick={() => dispatch(createPromo({ code: enteredCode, maxRedemptions: limit }))}
        >
          Create
        </button>
      </div>
      {createError && <p className="error">{createError.message}</p>}

      {details && (
        <p className="count">
          <strong>{details.remaining}</strong> of {details.maxRedemptions} left for {details.code}
        </p>
      )}
      {!details && !error && <p>Loading {code}...</p>}
      {error && (
        <p className="error">
          {error.message}
          {details && ' - showing the last known count'}
        </p>
      )}
    </section>
  );
}
