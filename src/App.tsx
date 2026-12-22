import { BrowserRouter } from "react-router-dom";
import { Toaster as Sonner } from "@/components/ui/sonner";
import { ErrorBoundary } from "@/components/shared/ErrorBoundary";
import Index from "./pages/Index.tsx";

const App = () => (
  <ErrorBoundary>
    <Sonner />
    <BrowserRouter basename={import.meta.env.BASE_URL}>
      <Index />
    </BrowserRouter>
  </ErrorBoundary>
);

export default App;
