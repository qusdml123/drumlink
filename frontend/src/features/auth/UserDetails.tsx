import type { AuthUser } from './types';

export function UserDetails({ user }: { user: AuthUser }) {
  return (
    <dl className="detail-list">
      <div>
        <dt>User ID</dt>
        <dd>{user.id}</dd>
      </div>
      <div>
        <dt>Email</dt>
        <dd>{user.email ?? '없음'}</dd>
      </div>
      <div>
        <dt>Provider</dt>
        <dd>{user.provider}</dd>
      </div>
      <div>
        <dt>Role</dt>
        <dd>{user.role}</dd>
      </div>
    </dl>
  );
}
