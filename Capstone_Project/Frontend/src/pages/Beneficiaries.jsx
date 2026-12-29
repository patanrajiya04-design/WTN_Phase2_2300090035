import { useState } from "react";
import { api } from "../api.js";
import { useLoad } from "../useLoad.js";
import Notice from "../components/Notice.jsx";
import Table from "../components/Table.jsx";

export default function Beneficiaries() {
  const { data, error, reload } = useLoad("/beneficiaries");
  const [problem, setProblem] = useState("");

  async function run(action) {
    setProblem("");
    try {
      await action();
      await reload();
    } catch (e) {
      setProblem(e.message);
    }
  }

  function add(event) {
    event.preventDefault();
    const form = event.target;
    run(async () => {
      await api("/beneficiaries", { method: "POST", body: Object.fromEntries(new FormData(form)) });
      form.reset();
    });
  }

  function rename(b) {
    const nickname = window.prompt("New nickname", b.nickname);
    if (nickname) run(() => api("/beneficiaries/" + b.id, { method: "PUT", body: { nickname } }));
  }

  return (
    <>
      <h1>Beneficiaries</h1>
      <Notice error={problem || error} />
      <form className="card row" onSubmit={add}>
        <label>Nickname<input name="nickname" required maxLength="50" /></label>
        <label>Account number<input name="accountNumber" required pattern="\d{12}" /></label>
        <button>Add beneficiary</button>
      </form>
      <Table
        head={["Nickname", "Holder", "Account number", ""]}
        rows={data.map((b) => ({
          key: b.id,
          cells: [b.nickname, b.holderName, b.accountNumber, (
            <span className="row">
              <button className="link" onClick={() => rename(b)}>Rename</button>
              <button className="link" onClick={() => run(() => api("/beneficiaries/" + b.id, { method: "DELETE" }))}>Remove</button>
            </span>
          )],
        }))}
      />
    </>
  );
}
