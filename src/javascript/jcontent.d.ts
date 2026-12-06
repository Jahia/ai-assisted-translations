// jContent is a remote of the app-shell. These are the parts of its API that the module reads.
declare module '@jahia/jcontent' {
    import type {SiteLanguage} from './RequestAssistedTranslation/types';

    export function useContentEditorContext(): {
        lang: string;
        nodeData: {
            path: string;
            lockedAndCannotBeEdited?: boolean;
            translationLanguages?: string[];
        };
        siteInfo: {
            languages: SiteLanguage[];
        };
    };

    export function useContentEditorConfigContext(): {
        sideBySideContext?: {
            lang?: string;
        };
    } | undefined;
}
