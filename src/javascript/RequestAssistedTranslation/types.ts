import type {ComponentType} from 'react';

export type SiteLanguage = {
    language: string;
    displayName: string;
    uiLanguageDisplayName?: string;
};

// The props that the action registry passes to the component of an action.
export type ActionComponentProps = {
    render: ComponentType<Record<string, unknown>>;
    loading?: ComponentType<Record<string, unknown>>;
    [key: string]: unknown;
};
