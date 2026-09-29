import { Construction } from "lucide-react";
import Link from "next/link";
import styles from "./page.module.css";

const labels: Record<string, string> = {
  comandas: "Comandas",
  mesas: "Mesas",
  produtos: "Produtos",
  categorias: "Categorias",
  estoque: "Estoque",
  clientes: "Clientes",
  caixa: "Caixa",
  vendas: "Vendas",
  relatorios: "Relatórios",
  funcionarios: "Funcionários",
  configuracoes: "Configurações",
};

export default async function PlaceholderPage({ params }: { params: Promise<{ slug: string[] }> }) {
  const { slug } = await params;
  const title = labels[slug[0]] ?? "Página";

  return (
    <section className={styles.emptyState}>
      <div className={styles.icon}><Construction size={26} /></div>
      <h1>{title}</h1>
      <p>Estrutura pronta. Esta funcionalidade entra em uma próxima fase do projeto.</p>
      <Link href="/dashboard">Voltar ao dashboard</Link>
    </section>
  );
}
