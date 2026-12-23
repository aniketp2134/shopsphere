import React from 'react';

export default function Footer() {
  return (
    <footer className="bg-dark text-light py-4 mt-5">
      <div className="container d-flex flex-column flex-md-row justify-content-between align-items-center gap-2">
        <div>
          <strong>ShopSphere</strong> – Advanced Java Full Stack E-commerce Platform
        </div>
        <div className="small text-secondary">
          Built with Java 17 · Spring Boot 3 · Spring Security JWT · ReactJS · MySQL 8 · Docker
        </div>
      </div>
    </footer>
  );
}
