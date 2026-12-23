import React from 'react';

export default function Loading({ message = 'Loading...' }) {
  return (
    <div className="text-center py-5">
      <div className="spinner-border text-primary" role="status"></div>
      <p className="mt-2 text-muted">{message}</p>
    </div>
  );
}
