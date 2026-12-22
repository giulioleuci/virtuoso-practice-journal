import { cloneElement, isValidElement, type ReactElement } from "react";
import { type VariantProps } from "class-variance-authority";

import { cn } from "@/lib/utils";
import { buttonVariants } from "@/components/ui/button-variants";
import { Button as HtmlButton, type ButtonHtmlProps } from "@/ui/html";

export interface ButtonProps extends ButtonHtmlProps, VariantProps<typeof buttonVariants> {
  asChild?: boolean;
}

export function Button({ className, variant, size, asChild, children, ...props }: ButtonProps) {
  const classes = cn(buttonVariants({ variant, size, className }));
  if (asChild && isValidElement(children)) {
    const child = children as ReactElement<{ className?: string }>;
    return cloneElement(child, { ...props, className: cn(classes, child.props.className) });
  }
  return <HtmlButton className={classes} {...props}>{children}</HtmlButton>;
}
