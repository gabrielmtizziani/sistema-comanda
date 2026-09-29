"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, Tags } from "lucide-react";
import { useState } from "react";
import { AdminCatalogGuard } from "./admin-catalog-guard";
import { catalogApi, type Category } from "./catalog-api";
import styles from "./catalog.module.css";

export function CategoriesView() { return <AdminCatalogGuard><CategoriesContent /></AdminCatalogGuard>; }

function CategoriesContent() {
  const queryClient = useQueryClient();
  const [editing, setEditing] = useState<Category | null>(null);
  const [formOpen, setFormOpen] = useState(false);
  const [name, setName] = useState("");
  const [displayOrder, setDisplayOrder] = useState("0");
  const [error, setError] = useState("");
  const categories = useQuery({ queryKey: ["categories"], queryFn: catalogApi.categories });
  const save = useMutation({
    mutationFn: () => editing ? catalogApi.updateCategory(editing.id, { name: name.trim(), displayOrder: Number(displayOrder) }) : catalogApi.createCategory({ name: name.trim(), displayOrder: Number(displayOrder) }),
    onSuccess: () => { setFormOpen(false); setError(""); queryClient.invalidateQueries({ queryKey: ["categories"] }); },
    onError: (failure: Error) => setError(failure.message),
  });
  const toggle = useMutation({
    mutationFn: ({ id, active }: { id: string; active: boolean }) => catalogApi.categoryStatus(id, active),
    onSuccess: () => { setError(""); queryClient.invalidateQueries({ queryKey: ["categories"] }); },
    onError: (failure: Error) => setError(failure.message),
  });
  function openForm(category: Category | null) {
    setEditing(category); setName(category?.name ?? ""); setDisplayOrder(String(category?.displayOrder ?? 0)); setError(""); setFormOpen(true);
  }

  return <div className={styles.page}>
    <div className={styles.heading}><div><h1>Categorias</h1><p>Organize o catálogo para sua equipe encontrar tudo rapidamente.</p></div><button className={styles.primaryButton} onClick={() => openForm(null)}><Plus size={18} /> Nova categoria</button></div>
    {formOpen && <form className={styles.inlineForm} onSubmit={(event) => { event.preventDefault(); if (name.trim()) save.mutate(); }}>
      <h2>{editing ? "Editar categoria" : "Nova categoria"}</h2>
      <div className={styles.formRow}><label className={styles.field}><span>Nome</span><input autoFocus required maxLength={100} value={name} onChange={(event) => setName(event.target.value)} placeholder="Ex.: Bebidas" /></label><label className={styles.field}><span>Ordem de exibição</span><input type="number" step="1" required value={displayOrder} onChange={(event) => setDisplayOrder(event.target.value)} /></label></div>
      <div className={styles.formActions}><button type="button" className={styles.secondaryButton} onClick={() => setFormOpen(false)}>Cancelar</button><button className={styles.primaryButton} disabled={save.isPending || !name.trim()}>{save.isPending ? "Salvando..." : "Salvar categoria"}</button></div>
    </form>}
    {error && <p className={styles.error} role="alert">{error}</p>}
    {categories.isLoading && <p className={styles.feedback}>Carregando categorias...</p>}
    {categories.isError && <div className={styles.empty}><h2>Não foi possível carregar</h2><p>{categories.error.message}</p><button className={styles.secondaryButton} onClick={() => categories.refetch()}>Tentar novamente</button></div>}
    {categories.data && (categories.data.length ? <div className={styles.tableWrap}><table className={styles.table}><thead><tr><th>Categoria</th><th>Ordem</th><th>Status</th><th><span className={styles.srOnly}>Ações</span></th></tr></thead><tbody>{categories.data.map((category) => <tr key={category.id}><td><strong>{category.name}</strong></td><td>{category.displayOrder}</td><td><span className={`${styles.badge} ${category.active ? styles.badgeActive : styles.badgeInactive}`}>{category.active ? "Ativa" : "Inativa"}</span></td><td className={styles.actions}><button className={styles.textButton} onClick={() => openForm(category)}>Editar</button><button className={styles.textButton} disabled={toggle.isPending} onClick={() => toggle.mutate({ id: category.id, active: !category.active })}>{category.active ? "Desativar" : "Ativar"}</button></td></tr>)}</tbody></table></div> : <div className={styles.empty}><Tags size={36} /><h2>Nenhuma categoria ainda</h2><p>Crie uma categoria antes de cadastrar produtos.</p><button className={styles.primaryButton} onClick={() => openForm(null)}>Criar categoria</button></div>)}
  </div>;
}
