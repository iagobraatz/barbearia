import { useState } from 'react'
import { NavLink, Navigate, Routes, Route } from 'react-router'
import { api } from './api'
import Agenda from './Agenda.jsx'
import Cadastro from './Cadastro.jsx'
import Usuarios from './Usuarios.jsx'
import MinhaSenha from './MinhaSenha.jsx'

const cadastros = {
  clientes: { titulo: 'Clientes', campos: [['nome', 'Nome'], ['telefone', 'Telefone']] },
  barbeiros: { titulo: 'Barbeiros', campos: [['nome', 'Nome']] },
  servicos: { titulo: 'Serviços', campos: [['nome', 'Nome'], ['preco', 'Preço (R$)', 'number'], ['duracaoMinutos', 'Duração (min)', 'number']] },
}

export default function App() {
  const [token, setToken] = useState(sessionStorage.getItem('token'))
  const [perfil, setPerfil] = useState(sessionStorage.getItem('perfil'))
  const [erro, setErro] = useState('')
  const [ocupado, setOcupado] = useState(false)

  async function entrar(e) {
    e.preventDefault()
    setErro('')
    setOcupado(true)
    try {
      const r = await api('/login', 'POST', Object.fromEntries(new FormData(e.target)))
      sessionStorage.setItem('token', r.token)
      sessionStorage.setItem('perfil', r.perfil)
      setPerfil(r.perfil)
      setToken(r.token)
    } catch (x) { setErro(x.message) }
    setOcupado(false)
  }

  const admin = perfil === 'ADMIN'

  if (!token || !perfil) return (
    <main className="login">
      <h1>Barbearia</h1>
      <form onSubmit={entrar}>
        <input name="usuario" placeholder="Usuário" required />
        <input name="senha" type="password" placeholder="Senha" required />
        <button disabled={ocupado}>Entrar</button>
        <p className="erro" role="alert">{erro}</p>
      </form>
    </main>
  )

  return (
    <>
      <nav>
        <NavLink to="/">Agenda</NavLink>
        {Object.entries(cadastros).map(([k, v]) => <NavLink key={k} to={'/' + k}>{v.titulo}</NavLink>)}
        {admin && <NavLink to="/usuarios">Usuários</NavLink>}
        <NavLink to="/senha">Minha senha</NavLink>
        <button onClick={() => { sessionStorage.clear(); setToken(null); setPerfil(null) }}>Sair</button>
      </nav>
      <main>
        <Routes>
          <Route path="/" element={<Agenda />} />
          {Object.entries(cadastros).map(([k, v]) => (
            <Route key={k} path={'/' + k} element={<Cadastro key={k} rota={k} {...v} somenteLeitura={!admin && k !== 'clientes'} />} />
          ))}
          {admin && <Route path="/usuarios" element={<Usuarios />} />}
          <Route path="/senha" element={<MinhaSenha />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </>
  )
}
