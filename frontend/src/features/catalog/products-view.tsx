"use client";

import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { ArrowRight, Package, Plus, Search } from "lucide-react";
import Link from "next/link";
import { useState } from "react";
import { AdminCatalogGuard } from "./admin-catalog-guard";
import { catalogApi, money, unitLabels } from "./catalog-api";
import styles from "./catalog.module.css";

export function ProductsView() {
  return <AdminCatalogGuard><ProductsContent /></AdminCatalogGuard>;
}

function ProductsContent() {
  const queryClient = useQueryClient();
  const [search, setSearch] = useState("");
  const [categoryId, setCategoryId] = useState("");
  const [active, setActive] = useState("true");
  const [lowStock, setLowStock] = useState(false);
  const [page, setPage] = useState(0);
  const [actionError, setActionError] = useState("");

  const params = new URLSearchParams({ page: String(page), size: "20" });
  if (search.trim()) params.set("search", search.trim());
  if (categoryId) params.set("categoryId", categoryId);
  if (active !== "all") params.set("active", active);
  if (lowStock) params.set("lowStock", "true");

  const categories = useQuery({ queryKey: ["categories"], queryFn: catalogApi.categories });
  const products = useQuery({ queryKey: ["products", params.toString()], queryFn: () => catalogApi.products(params) });
  const toggle = useMutation({
    mutationFn: ({ id, next }: { id: string; next: boolean }) => catalogApi.productStatus(id, next),
    onSuccess: () => { setActionError(""); queryClient.invalidateQueries({ queryKey: ["products"] }); },
    onError: (error: Error) => setActionError(error.message),
  });

  return <div className={styles.page}>
    <div className={styles.heading}>
      <div><h1>Produtos</h1><p>Seu catálogo, preços e disponibilidade em um só lugar.</p></div>
      <Link className={styles.primaryButton} href="/produtos/novo"><Plus size={18} /> Novo produto</Link>
    </div>

    <div className={styles.toolbar}>
      <label className={styles.searchField}><Search size={18} /><span className={styles.srOnly}>Buscar produto ou SKU</span><input value={search} onChange={(event) => { setSearch(event.target.value); setPage(0); }} placeholder="Buscar produto ou SKU" /></label>
      <label className={styles.filter}><span>Categoria</span><select value={categoryId} onChange={(event) => { setCategoryId(event.target.value); setPage(0); }}><option value="">Todas</option>{categories.data?.map((category) => <option key={category.id} value={category.id}>{category.name}</option>)}</select></label>
      <label className={styles.filter}><span>Status</span><select value={active} onChange={(event) => { setActive(event.target.value); setPage(0); }}><option value="true">Ativos</option><option value="false">Inativos</option><option value="all">Todos</option></select></label>
      <label className={styles.checkFilter}><input type="checkbox" checked={lowStock} onChange={(event) => { setLowStock(event.target.checked); setPage(0); }} /> Estoque baixo</label>
    </div>

    {actionError && <p className={styles.error} role="alert">{actionError}</p>}
    {products.isLoading && <p className={styles.feedback}>Carregando produtos...</p>}
    {products.isError && <div className={styles.empty}><h2>Não foi possível carregar</h2><p>{products.error.message}</p><button className={styles.secondaryButton} onClick={() => products.refetch()}>Tentar novamente</button></div>}
    {products.data && (products.data.content.length ? <>
      <div className={styles.tableWrap}><table className={styles.table}><thead><tr><th>Produto</th><th>Categoria</th><th>Preço</th><th>Estoque</th><th>Status</th><th><span className={styles.srOnly}>Ações</span></th></tr></thead><tbody>
        {products.data.content.map((product) => {
          const isLow = product.trackStock && product.stockQuantity <= product.minimumStock;
          return <tr key={product.id}>
            <td><Link className={styles.productName} href={`/produtos/${product.id}`}>{product.name}</Link><span className={styles.cellSub}>{product.sku || "Sem SKU"}</span></td>
            <td>{product.categoryName}</td><td className={styles.numeric}>{money(product.salePrice)}</td>
            <td>{product.trackStock ? <span className={isLow ? styles.lowStock : ""}>{product.stockQuantity} {unitLabels[product.unit].toLowerCase()}{isLow && <small>Baixo</small>}</span> : <span className={styles.muted}>Não controlado</span>}</td>
            <td><span className={`${styles.badge} ${product.active ? styles.badgeActive : styles.badgeInactive}`}>{product.active ? "Ativo" : "Inativo"}</span></td>
            <td className={styles.actions}><Link className={styles.textButton} href={`/produtos/${product.id}`}>Editar <ArrowRight size={15} /></Link><button className={styles.textButton} disabled={toggle.isPending} onClick={() => toggle.mutate({ id: product.id, next: !product.active })}>{product.active ? "Desativar" : "Ativar"}</button></td>
          </tr>;
        })}
      </tbody></table></div>
      <div className={styles.pagination}><span>{products.data.totalElements} produto{products.data.totalElements === 1 ? "" : "s"} · Página {page + 1} de {products.data.totalPages}</span><div><button className={styles.secondaryButton} disabled={page === 0} onClick={() => setPage((value) => value - 1)}>Anterior</button><button className={styles.secondaryButton} disabled={page + 1 >= products.data.totalPages} onClick={() => setPage((value) => value + 1)}>Próxima</button></div></div>
    </> : <div className={styles.empty}><Package size={36} /><h2>Nenhum produto encontrado</h2><p>{search || categoryId || lowStock || active !== "true" ? "Experimente alterar os filtros." : "Comece criando o primeiro produto do seu catálogo."}</p><Link className={styles.primaryButton} href="/produtos/novo">Criar produto</Link></div>)}
  </div>;
}
