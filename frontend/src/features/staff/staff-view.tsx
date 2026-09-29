"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, Users } from "lucide-react";
import { useState } from "react";
import { AdminCatalogGuard } from "@/features/catalog/admin-catalog-guard";
import { useAuth } from "@/features/auth/auth-context";
import { staffApi, type StaffInput, type StaffMember, type StaffRole } from "./staff-api";
import styles from "./staff.module.css";

const blank: StaffInput = { name: "", email: "", password: "", role: "ATTENDANT", active: true };

export function StaffView() {
  return <AdminCatalogGuard><StaffContent /></AdminCatalogGuard>;
}

function StaffContent() {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState<StaffMember | null>(null);
  const [open, setOpen] = useState(false);
  const [form, setForm] = useState<StaffInput>(blank);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const staff = useQuery({ queryKey: ["staff", page], queryFn: () => staffApi.list(page) });
  const save = useMutation({
    mutationFn: () => editing ? staffApi.update(editing.id, { ...form, password: form.password || undefined }) : staffApi.create(form),
    onSuccess: () => { setOpen(false); setError(""); setNotice(editing ? "Funcionário atualizado." : "Funcionário cadastrado."); queryClient.invalidateQueries({ queryKey: ["staff"] }); },
    onError: (failure: Error) => setError(failure.message),
  });
  const toggle = useMutation({
    mutationFn: ({ id, active }: { id: string; active: boolean }) => staffApi.status(id, active),
    onSuccess: () => { setError(""); setNotice("Status atualizado."); queryClient.invalidateQueries({ queryKey: ["staff"] }); },
    onError: (failure: Error) => setError(failure.message),
  });

  function openForm(member: StaffMember | null) {
    setEditing(member);
    setForm(member ? { name: member.name, email: member.email, password: "", role: member.role, active: member.active } : { ...blank });
    setError(""); setNotice(""); setOpen(true);
  }
  function field<K extends keyof StaffInput>(key: K, value: StaffInput[K]) { setForm((current) => ({ ...current, [key]: value })); }

  return <div className={styles.page}>
    <div className={styles.heading}><div><h1>Funcionários</h1><p>Gerencie quem pode operar e administrar este estabelecimento.</p></div><button className={styles.primary} onClick={() => openForm(null)}><Plus size={18} /> Novo funcionário</button></div>
    {open && <form className={styles.form} onSubmit={(event) => { event.preventDefault(); save.mutate(); }}>
      <h2>{editing ? "Editar funcionário" : "Novo funcionário"}</h2>
      <div className={styles.grid}>
        <label className={styles.field}><span>Nome</span><input required maxLength={120} autoFocus value={form.name} onChange={(event) => field("name", event.target.value)} /></label>
        <label className={styles.field}><span>E-mail</span><input required type="email" maxLength={180} autoComplete="off" value={form.email} onChange={(event) => field("email", event.target.value)} /></label>
        <label className={styles.field}><span>{editing ? "Nova senha (opcional)" : "Senha"}</span><input required={!editing} type="password" minLength={8} maxLength={72} autoComplete="new-password" value={form.password ?? ""} onChange={(event) => field("password", event.target.value)} /><small>Mínimo de 8 caracteres.</small></label>
        <label className={styles.field}><span>Função</span><select value={form.role} onChange={(event) => field("role", event.target.value as StaffRole)} disabled={editing?.id === user?.id}><option value="ATTENDANT">Atendente</option><option value="ADMIN">Administrador</option></select></label>
      </div>
      <label className={styles.checkbox}><input type="checkbox" checked={form.active} disabled={editing?.id === user?.id} onChange={(event) => field("active", event.target.checked)} /> Acesso ativo</label>
      {error && <p className={styles.error} role="alert">{error}</p>}
      <div className={styles.formActions}><button type="button" className={styles.secondary} onClick={() => setOpen(false)}>Cancelar</button><button className={styles.primary} disabled={save.isPending}>{save.isPending ? "Salvando..." : "Salvar funcionário"}</button></div>
    </form>}
    {notice && <p className={styles.notice} role="status">{notice}</p>}
    {!open && error && <p className={styles.error} role="alert">{error}</p>}
    {staff.isLoading && <p className={styles.feedback}>Carregando funcionários...</p>}
    {staff.isError && <div className={styles.empty}><h2>Não foi possível carregar</h2><p>{staff.error.message}</p><button className={styles.secondary} onClick={() => staff.refetch()}>Tentar novamente</button></div>}
    {staff.data && (staff.data.content.length ? <div className={styles.tableWrap}><table className={styles.table}><thead><tr><th>Funcionário</th><th>Função</th><th>Status</th><th><span className={styles.srOnly}>Ações</span></th></tr></thead><tbody>{staff.data.content.map((member) => <tr key={member.id}><td><strong>{member.name}</strong><span className={styles.email}>{member.email}</span></td><td>{member.role === "ADMIN" ? "Administrador" : "Atendente"}</td><td><span className={`${styles.badge} ${member.active ? styles.active : styles.inactive}`}>{member.active ? "Ativo" : "Inativo"}</span></td><td className={styles.actions}><button className={styles.textButton} onClick={() => openForm(member)}>Editar</button><button className={styles.textButton} disabled={toggle.isPending || member.id === user?.id} onClick={() => toggle.mutate({ id: member.id, active: !member.active })}>{member.active ? "Desativar" : "Ativar"}</button></td></tr>)}</tbody></table></div> : <div className={styles.empty}><Users size={34} /><h2>Nenhum funcionário encontrado</h2><p>Cadastre alguém para começar a delegar a operação.</p><button className={styles.primary} onClick={() => openForm(null)}>Cadastrar funcionário</button></div>)}
    {staff.data && staff.data.totalPages > 1 && <nav className={styles.pagination} aria-label="Páginas de funcionários"><span>{staff.data.totalElements} funcionários</span><div><button className={styles.secondary} disabled={page === 0} onClick={() => setPage(page - 1)}>Anterior</button><span>Página {page + 1} de {staff.data.totalPages}</span><button className={styles.secondary} disabled={page + 1 >= staff.data.totalPages} onClick={() => setPage(page + 1)}>Próxima</button></div></nav>}
  </div>;
}
