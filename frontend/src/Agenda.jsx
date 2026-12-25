import { useEffect, useState } from 'react'
import { api } from './api'

const hoje = () => new Date().toLocaleDateString('sv-SE')
const listas = [['clienteId', 'Cliente', 'clientes'], ['barbeiroId', 'Barbeiro', 'barbeiros'], ['servicoId', 'Serviço', 'servicos']]

export default function Agenda() {
  const [dia, setDia] = useState(hoje())
  const [itens, setItens] = useState([])
  const [opcoes, setOpcoes] = useState({})
  const [erro, setErro] = useState('')

  const carregar = () => api('/agendamentos?dia=' + dia).then(setItens).catch(x => setErro(x.message))
  useEffect(() => { if (dia) carregar() }, [dia])
  useEffect(() => {
    listas.forEach(([, , rota]) =>
      api('/' + rota).then(d => setOpcoes(o => ({ ...o, [rota]: d }))).catch(x => setErro(x.message)))
  }, [])

  async function executar(acao) {
    try { setErro(''); await acao(); await carregar() } catch (x) { setErro(x.message) }
  }

  function agendar(e) {
    e.preventDefault()
    const formulario = e.target
    const { hora, ...d } = Object.fromEntries(new FormData(formulario))
    executar(async () => {
      await api('/agendamentos', 'POST', { ...d, inicio: `${dia}T${hora}:00` })
      formulario.reset()
    })
  }

  return (
    <>
      <h1>Agenda do dia</h1>
      <input type="date" value={dia} onChange={e => { setErro(''); setDia(e.target.value) }} />
      <form onSubmit={agendar}>
        {listas.map(([nome, rotulo, rota]) => (
          <select key={nome} name={nome} required defaultValue="">
            <option value="" disabled>{rotulo}</option>
            {opcoes[rota]?.map(o => <option key={o.id} value={o.id}>{o.nome}</option>)}
          </select>
        ))}
        <input name="hora" type="time" required />
        <button>Agendar</button>
      </form>
      <p className="erro">{erro}</p>
      {!itens.length && <p>Nenhum horário neste dia. Use o formulário acima para agendar.</p>}
      <ul>
        {itens.map(a => (
          <li key={a.id} className={a.status}>
            <b>{a.inicio.slice(11, 16)} às {a.fim.slice(11, 16)}</b>
            <span>{a.cliente.nome}: {a.servico.nome} com {a.barbeiro.nome} ({a.status.toLowerCase()})</span>
            {a.status === 'AGENDADO' && <>
              <button onClick={() => executar(() => api(`/agendamentos/${a.id}/CONCLUIDO`, 'PATCH'))}>Concluir</button>
              <button onClick={() => executar(() => api(`/agendamentos/${a.id}/CANCELADO`, 'PATCH'))}>Cancelar</button>
            </>}
          </li>
        ))}
      </ul>
    </>
  )
}
