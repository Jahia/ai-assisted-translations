import {graphql} from 'gql.tada';

const getMutationTranslateNode = graphql(`mutation TranslateNode($path:String!,$sourceLanguage:String!,$targetLanguage:String!) {
        jcr{
            mutateNode(pathOrId: $path) {
                translateNode(sourceLocale: $sourceLanguage, targetLocale: $targetLanguage){
                    message
                    successful
                }
            }
        }
    }`);

const suggestTranslationForLanguage = graphql(`query SuggestTranslationForLanguage($path:String!, $sourceLanguage:String!, $targetLanguage:String!) {
    jcr {
        nodeByPath(path: $path) {
            translationSuggestions(sourceLanguage: $sourceLanguage, targetLanguage: $targetLanguage) {
                fieldName
                translatedValue
            }
        }
    }
}`);
export {getMutationTranslateNode, suggestTranslationForLanguage};
