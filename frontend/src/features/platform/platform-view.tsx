"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Building2, Plus } from "lucide-react";
import { useState } from "react";
import { platformApi, type Establishment, type EstablishmentInput } from "./platform-api";
import styles from "./platform.module.css";

const emptyForm: EstablishmentInput = { name: "", slug: "", adminName: "", adminEmail: "", adminPassword: "" };

export function PlatformView() {
  const client = useQueryClient();
  const [page, setPage] = useState(0);
  const [formOpen, setFormOpen] = useState(false);
  const [form, setForm] = useState<EstablishmentInput>(emptyForm);
  const [confirmBlock, setConfirmBlock] = useState<string | null>(null);
  const [resetFor, setResetFor] = useState<Establishment | null>(null);
  const [newPassword, setNewPassword] = useState("");
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const establishments = useQuery({ queryKey: ["platform-tenants", page], queryFn: () => platformApi.list(page), refetchOnMount: "always" });
  const refresh = () => client.invalidateQueries({ queryKey: ["platform-tenants"] });

  const create = useMutation({
    mutationFn: () => platformApi.create(form),
    onSuccess: (created) => {
      setFormOpen(false); setForm(emptyForm); setError("");
      setNotice(`${created.name} criado. Envie as credenciais iniciais ao administrador por um canal seguro.`);
      setPage(0); refresh();
    },
    onError: (failure: Error) => setError(failure.message),
  });
  const status = useMutation({
    mutationFn: ({ id, active }: { id: string; active: boolean }) => platformApi.status(id, active),
    onSuccess: (changed) => {
      setConfirmBlock(null); setError("");
      setNotice(changed.active ? `${changed.name} reativado.` : `${changed.name} bloqueado. Os usuários perderam acesso.`);
      refresh();
    },
    onError: (failure: Error) => setError(failure.message),
  });
  const reset = useMutation({
    mutationFn: () => platformApi.resetAdminPassword(resetFor!.id, resetFor!.adminId!, newPassword),
    onSuccess: () => {
      setNotice("Senha do administrador redefinida. Envie a nova senha por um canal seguro.");
      setResetFor(null); setNewPassword(""); setError("");
    },
    onError: (failure: Error) => setError(failure.message),
  });

  function field<K extends keyof EstablishmentInput>(key: K, value: EstablishmentInput[K]) {
    setForm((current) => ({ ...current, [key]: value }));
  }

  return <div className={styles.page}>
    <div className={styles.heading}><div><h1>Estabelecimentos</h1><p>Crie contas e controle o acesso de cada operação GoUp.</p></div><button className={styles.primary} onClick={() => { setFormOpen(true); setError(""); setNotice(""); }}><Plus size={18} /> Novo estabelecimento</button></div>
    {formOpen && <form className={styles.form} onSubmit={(event) => { event.preventDefault(); create.mutate(); }}>
      <div className={styles.formTitle}><h2>Criar estabelecimento</h2><p>O primeiro administrador é criado junto com a conta.</p></div>
      <div className={styles.grid}>
        <label className={styles.field}><span>Nome do estabelecimento</span><input required maxLength={120} autoFocus value={form.name} onChange={(event) => field("name", event.target.value)} placeholder="Ex.: Café Centro" /></label>
        <label className={styles.field}><span>Identificador</span><input required minLength={3} maxLength={80} pattern="[a-z0-9]+(-[a-z0-9]+)*" value={form.slug} onChange={(event) => field("slug", event.target.value.toLowerCase().replaceAll(" ", "-"))} placeholder="cafe-centro" /><small>Minúsculas, números e hífens; não pode ser alterado depois.</small></label>
        <label className={styles.field}><span>Nome do administrador</span><input required maxLength={120} value={form.adminName} onChange={(event) => field("adminName", event.target.value)} /></label>
        <label className={styles.field}><span>E-mail do administrador</span><input required type="email" maxLength={180} value={form.adminEmail} onChange={(event) => field("adminEmail", event.target.value)} /></label>
        <label className={styles.field}><span>Senha inicial</span><input required type="password" autoComplete="new-password" minLength={12} maxLength={72} value={form.adminPassword} onChange={(event) => field("adminPassword", event.target.value)} /><small>Mínimo de 12 caracteres. Não aparecerá novamente.</small></label>
      </div>
      {error && <p className={styles.error} role="alert">{error}</p>}
      <div className={styles.formActions}><button type="button" className={styles.secondary} onClick={() => { setFormOpen(false); setError(""); }}>Cancelar</button><button className={styles.primary} disabled={create.isPending}>{create.isPending ? "Criando..." : "Criar conta e administrador"}</button></div>
    </form>}
    {notice && <p className={styles.notice} role="status">{notice}</p>}
    {!formOpen && error && <p className={styles.error} role="alert">{error}</p>}
    {establishments.isLoading && <p className={styles.feedback}>Carregando estabelecimentos...</p>}
    {establishments.isError && <div className={styles.empty}><h2>Não foi possível carregar</h2><p>{establishments.error.message}</p><button className={styles.secondary} onClick={() => establishments.refetch()}>Tentar novamente</button></div>}
    {establishments.data && (establishments.data.content.length ? <div className={styles.tableWrap}><table className={styles.table}><thead><tr><th>Estabelecimento</th><th>Administrador</th><th>Status</th><th><span className={styles.srOnly}>Ações</span></th></tr></thead><tbody>{establishments.data.content.map((tenant) => <tr key={tenant.id}><td><strong>{tenant.name}</strong><span className={styles.sub}>{tenant.slug}</span></td><td><strong>{tenant.adminName ?? "Sem administrador"}</strong><span className={styles.sub}>{tenant.adminEmail ?? "—"}</span></td><td><span className={`${styles.badge} ${tenant.active ? styles.active : styles.blocked}`}>{tenant.active ? "Ativo" : "Bloqueado"}</span></td><td className={styles.actions}>{confirmBlock === tenant.id ? <span className={styles.confirm}><span>Bloquear todos os usuários?</span><button className={styles.danger} disabled={status.isPending} onClick={() => status.mutate({ id: tenant.id, active: false })}>Confirmar</button><button className={styles.textButton} onClick={() => setConfirmBlock(null)}>Cancelar</button></span> : <><button className={styles.textButton} disabled={!tenant.adminId} onClick={() => { setResetFor(tenant); setNewPassword(""); setError(""); }}>Redefinir senha</button><button className={tenant.active ? styles.danger : styles.textButton} disabled={status.isPending} onClick={() => tenant.active ? setConfirmBlock(tenant.id) : status.mutate({ id: tenant.id, active: true })}>{tenant.active ? "Bloquear" : "Reativar"}</button></>}</td></tr>)}</tbody></table></div> : <div className={styles.empty}><Building2 size={32} /><h2>Nenhum estabelecimento ainda</h2><p>Crie a primeira conta para liberar o acesso do administrador.</p><button className={styles.primary} onClick={() => setFormOpen(true)}>Criar estabelecimento</button></div>)}
    {resetFor && <form className={styles.form} onSubmit={(event) => { event.preventDefault(); reset.mutate(); }}><div className={styles.formTitle}><h2>Redefinir senha de {resetFor.adminName}</h2><p>{resetFor.name} · {resetFor.adminEmail}. As sessões de renovação desse administrador serão encerradas.</p></div><label className={styles.field}><span>Nova senha</span><input required autoFocus type="password" autoComplete="new-password" minLength={12} maxLength={72} value={newPassword} onChange={(event) => setNewPassword(event.target.value)} /></label>{error && <p className={styles.error} role="alert">{error}</p>}<div className={styles.formActions}><button type="button" className={styles.secondary} onClick={() => { setResetFor(null); setNewPassword(""); setError(""); }}>Cancelar</button><button className={styles.primary} disabled={reset.isPending || newPassword.length < 12}>{reset.isPending ? "Salvando..." : "Redefinir senha"}</button></div></form>}
    {establishments.data && establishments.data.totalPages > 1 && <nav className={styles.pagination} aria-label="Páginas de estabelecimentos"><span>{establishments.data.totalElements} estabelecimentos</span><div><button className={styles.secondary} disabled={page === 0} onClick={() => setPage(page - 1)}>Anterior</button><span>Página {page + 1} de {establishments.data.totalPages}</span><button className={styles.secondary} disabled={page + 1 >= establishments.data.totalPages} onClick={() => setPage(page + 1)}>Próxima</button></div></nav>}
  </div>;
}
