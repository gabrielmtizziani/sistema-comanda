import styles from "./brand.module.css";

interface BrandProps {
  inverse?: boolean;
  compact?: boolean;
}

export function Brand({ inverse = false, compact = false }: BrandProps) {
  return (
    <div className={`${styles.brand} ${inverse ? styles.inverse : ""}`} aria-label="GoUp Comandas">
      <svg className={styles.mark} viewBox="0 0 36 36" aria-hidden="true">
        <rect x="2" y="2" width="32" height="32" rx="10" />
        <path d="M12 12.5h12M12 18h8.5M12 23.5h5" />
        <path className={styles.accent} d="m22 22 3 3 5-6" />
      </svg>
      {!compact && (
        <span className={styles.name}>
          GoUp <strong>Comandas</strong>
        </span>
      )}
    </div>
  );
}
