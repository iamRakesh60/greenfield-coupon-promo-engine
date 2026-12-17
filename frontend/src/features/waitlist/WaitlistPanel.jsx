import React, { useEffect, useState } from 'react';
import { useDispatch, useSelector } from 'react-redux';
import { fetchWaitlist, promoteFromWaitlist } from './waitlistSlice';

export default function WaitlistPanel({ onSelect }) {
  const dispatch = useDispatch();
  const { list, status, error, lastPromotion } = useSelector((state) => state.waitlist);
  const [tableId, setTableId] = useState(3);

  useEffect(() => {
    dispatch(fetchWaitlist());
  }, [dispatch]);

  const handlePromote = (waitlistId) => {
    dispatch(promoteFromWaitlist({ waitlistId, tableId }));
  };

  return (
    <div>
      <h2>Waitlist</h2>
      <div style={{ marginBottom: 12 }}>
        <label>
          Table to seat at:{' '}
          <input type="number" value={tableId} onChange={(e) => setTableId(Number(e.target.value))} />
        </label>
      </div>

      {status === 'loading' && <p>Loading...</p>}
      {status === 'failed' && <p style={{ color: 'red' }}>Error: {error}</p>}
      {lastPromotion && <p>Last promotion: table {lastPromotion.tableId} - {lastPromotion.partyName}</p>}

      <table border="1" cellPadding="6" style={{ borderCollapse: 'collapse', width: '100%' }}>
        <thead>
          <tr>
            <th>ID</th>
            <th>Party</th>
            <th>Size</th>
            <th>VIP</th>
            <th>Joined</th>
            <th>Actions</th>
          </tr>
        </thead>
        <tbody>
          {list.map((e) => (
            <tr key={e.id}>
              <td>{e.id}</td>
              <td>{e.partyName}</td>
              <td>{e.partySize}</td>
              <td>{e.vip ? 'yes' : 'no'}</td>
              <td>{e.joinedAt}</td>
              <td>
                <button onClick={() => onSelect(e.id)}>Watch wait time</button>{' '}
                <button onClick={() => handlePromote(e.id)}>Promote</button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
