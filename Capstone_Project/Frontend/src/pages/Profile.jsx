import { useState } from "react";
import { api } from "../api.js";
import { useLoad } from "../useLoad.js";
import Notice from "../components/Notice.jsx";

export default function Profile() {
  const { data, error } = useLoad("/customers/me", null);
  const [message, setMessage] = useState({});

  async function save(event) {
    event.preventDefault();
    try {
      await api("/customers/me", { method: "PUT", body: Object.fromEntries(new FormData(event.target)) });
      setMessage({ success: "Profile saved." });
    } catch (e) {
      setMessage({ error: e.message });
    }
  }

  return (
    <>
      <h1>My profile</h1>
      <Notice error={message.error || error} success={message.success} />
      {data && (
        <form className="card" onSubmit={save}>
          <label>Full name<input name="fullName" defaultValue={data.fullName || ""} required /></label>
          <label>Email<input name="email" type="email" defaultValue={data.email || ""} required /></label>
          <label>Phone<input name="phone" pattern="\d{10}" defaultValue={data.phone || ""} required /></label>
          <label>Address<input name="address" maxLength="200" defaultValue={data.address || ""} /></label>
          <button>Save</button>
        </form>
      )}
    </>
  );
}
