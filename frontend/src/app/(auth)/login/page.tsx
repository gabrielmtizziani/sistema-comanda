import type { Metadata } from "next";
import { Clock3, Layers3, ShieldCheck } from "lucide-react";
import { Suspense } from "react";
import { Brand } from "@/components/layout/brand";
import { LoginForm } from "@/features/auth/login-form";
import styles from "./page.module.css";

export const metadata: Metadata = { title: "Entrar" };

export default function LoginPage() {
  return (
    <main className={styles.page}>
      <section className={styles.brandPanel} aria-label="Sobre o GoUp Comandas">
        <Brand inverse />

        <div className={styles.message}>
          <h2>Seu salão em ritmo certo.</h2>
          <p>Comandas, atendimento e caixa organizados para a equipe trabalhar sem perder tempo.</p>
        </div>

        <div className={styles.signalBoard} aria-hidden="true">
          <div className={styles.signalTop}>
            <span>Operação agora</span>
            <strong>Em serviço</strong>
          </div>
          <div className={styles.ticketRow}>
            <div>
              <strong>#032</strong>
              <span>Mesa 04</span>
            </div>
            <span className={styles.open}>Aberta</span>
          </div>
          <div className={styles.ticketRow}>
            <div>
              <strong>#031</strong>
              <span>Balcão</span>
            </div>
            <span className={styles.waiting}>Pagamento</span>
          </div>
        </div>

        <ul className={styles.benefits}>
          <li><Clock3 size={18} /> Atendimento mais rápido</li>
          <li><Layers3 size={18} /> Operação em um só lugar</li>
          <li><ShieldCheck size={18} /> Dados protegidos por estabelecimento</li>
        </ul>
      </section>

      <section className={styles.formPanel}>
        <div className={styles.mobileBrand}><Brand /></div>
        <Suspense fallback={<div className={styles.formSkeleton} aria-label="Carregando formulário" />}>
          <LoginForm />
        </Suspense>
        <p className={styles.support}>Problemas para acessar? Procure o administrador do estabelecimento.</p>
      </section>
    </main>
  );
}
