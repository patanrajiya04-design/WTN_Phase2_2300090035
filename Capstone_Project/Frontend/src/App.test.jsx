import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { afterEach, expect, test, vi } from "vitest";
import App from "./App.jsx";
import { AuthProvider } from "./auth.jsx";

const SOURCE = { accountNumber: "100000000001", type: "SAVINGS", status: "ACTIVE", balance: 8000 };

function reply(data, status = 200) {
  return Promise.resolve({ ok: status < 400, status, text: () => Promise.resolve(JSON.stringify(data)) });
}

function open(path) {
  render(
    <MemoryRouter initialEntries={[path]}>
      <AuthProvider>
        <App />
      </AuthProvider>
    </MemoryRouter>
  );
}

const signedIn = (role) =>
  sessionStorage.setItem("bank-user", JSON.stringify({ token: "t", username: "asha", role }));

afterEach(() => {
  sessionStorage.clear();
  vi.unstubAllGlobals();
});

test("a visitor who is not signed in gets the login page", () => {
  open("/transfer");
  expect(screen.getByRole("heading", { name: "Sign in" })).toBeInTheDocument();
});

test("a customer sees customer pages and no admin dashboard", () => {
  vi.stubGlobal("fetch", () => reply([]));
  signedIn("CUSTOMER");
  open("/");
  expect(screen.getByRole("link", { name: "Transfer" })).toBeInTheDocument();
  expect(screen.queryByRole("link", { name: "Dashboard" })).not.toBeInTheDocument();
});

test("sending 5000 shows the reference number", async () => {
  const fetchMock = vi.fn((url, options) => {
    if (url === "/api/accounts") return reply([SOURCE]);
    if (url === "/api/transfers" && options.method === "POST") {
      return reply({ reference: "TXN123", amount: 5000, toAccount: "100000000002" }, 201);
    }
    return reply([]);
  });
  vi.stubGlobal("fetch", fetchMock);
  signedIn("CUSTOMER");
  open("/transfer");

  await screen.findByRole("option", { name: /100000000001/ });
  await userEvent.type(screen.getByLabelText("To account number"), "100000000002");
  await userEvent.type(screen.getByLabelText("Amount (₹)"), "5000");
  await userEvent.click(screen.getByRole("button", { name: "Send money" }));

  expect(await screen.findByText("TXN123")).toBeInTheDocument();
  const sent = JSON.parse(fetchMock.mock.calls.find(([, o]) => o.method === "POST")[1].body);
  expect(sent).toMatchObject({ fromAccount: "100000000001", amount: 5000 });
});
