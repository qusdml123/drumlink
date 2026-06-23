import type { AnchorHTMLAttributes, MouseEvent } from 'react';

import { isInternalAppHref, navigateTo } from './router';

type AppLinkProps = AnchorHTMLAttributes<HTMLAnchorElement> & {
  href: string;
};

export function AppLink({ href, onClick, ...props }: AppLinkProps) {
  function handleClick(event: MouseEvent<HTMLAnchorElement>) {
    onClick?.(event);

    if (
      event.defaultPrevented ||
      event.button !== 0 ||
      event.metaKey ||
      event.altKey ||
      event.ctrlKey ||
      event.shiftKey ||
      props.target ||
      !isInternalAppHref(href)
    ) {
      return;
    }

    event.preventDefault();
    navigateTo(href);
  }

  return <a href={href} onClick={handleClick} {...props} />;
}
