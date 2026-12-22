import { Input, type InputProps } from "@/components/ui/input";

export type TextareaProps = InputProps;

export const Textarea = (props: TextareaProps) => <Input multiline {...props} />;
